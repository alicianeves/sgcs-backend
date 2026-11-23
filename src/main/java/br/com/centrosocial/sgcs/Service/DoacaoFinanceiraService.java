package br.com.centrosocial.sgcs.Service;

import br.com.centrosocial.sgcs.DTO.Financeiro.DoacaoFinanceiraDTO.*;
import br.com.centrosocial.sgcs.Exception.ConflictException;
import br.com.centrosocial.sgcs.Exception.ResourceNotFoundException;
import br.com.centrosocial.sgcs.Models.Financeiro.*;
import br.com.centrosocial.sgcs.Models.Financeiro.DoacaoFinanceira.*;
import br.com.centrosocial.sgcs.Models.Pessoa.*;
import br.com.centrosocial.sgcs.Repository.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Locale;
import org.hibernate.Hibernate;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DoacaoFinanceiraService {
    private final DoacaoFinanceiraRepository doacoes;
    private final MovimentoRepository movimentos;
    private final CaixaRepository caixas;
    private final PessoaRepository pessoas;
    private final FisicaRepository fisicas;
    private final Clock relogio;

    public DoacaoFinanceiraService(DoacaoFinanceiraRepository doacoes, MovimentoRepository movimentos,
            CaixaRepository caixas, PessoaRepository pessoas, FisicaRepository fisicas, Clock relogio) {
        this.doacoes = doacoes;
        this.movimentos = movimentos;
        this.caixas = caixas;
        this.pessoas = pessoas;
        this.fisicas = fisicas;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public Pagina listar(String busca, LocalDate inicio, LocalDate fim, TipoDoador tipo, FormaRecebimento forma,
            Situacao situacao, int pagina, int tamanho) {
        if (inicio != null && fim != null && inicio.isAfter(fim)) {
            throw new IllegalArgumentException("O início do período não pode ser posterior ao fim.");
        }
        if (pagina < 0 || tamanho < 1 || tamanho > 100 || (long) pagina * tamanho > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Paginação inválida.");
        }
        String termo = texto(busca);
        return Pagina.de(doacoes.buscar(termo == null ? null : padrao(termo), inicio, fim, tipo, forma,
                situacao, PageRequest.of(pagina, tamanho)).map(this::resumo));
    }

    @Transactional(readOnly = true)
    public java.util.List<Doador> buscarDoadores(TipoDoador tipo, String busca) {
        String padrao = padrao(busca == null ? "" : busca.strip());
        var limite = PageRequest.of(0, 20);
        return switch (tipo) {
            case FISICA -> doacoes.buscarFisicas(padrao, limite).stream().map(this::doador).toList();
            case JURIDICA -> doacoes.buscarJuridicas(padrao, limite).stream().map(this::doador).toList();
            case ANONIMA -> throw new IllegalArgumentException("Selecione Pessoa Física ou Jurídica.");
        };
    }

    @Transactional(readOnly = true)
    public Detalhe consultar(Long id) {
        return detalhe(doacoes.findById(id).orElseThrow(DoacaoFinanceiraService::naoEncontrada));
    }

    @Transactional
    public Registro registrar(Cadastro dados, String chave, Long atorId) {
        if (chave == null || !chave.matches("[!-~]{1,128}")) {
            throw new IllegalArgumentException("Informe uma chave de idempotência válida.");
        }
        BigDecimal valor = new BigDecimal(dados.valor()).setScale(2);
        if (valor.signum() <= 0) throw new IllegalArgumentException("O valor deve ser maior que zero.");
        String descricao = texto(dados.descricaoForma());
        if ((dados.formaRecebimento() == FormaRecebimento.OUTRA) != (descricao != null)) {
            throw new IllegalArgumentException("Informe a descrição somente quando a forma for Outra.");
        }
        boolean anonima = dados.tipoDoador() == TipoDoador.ANONIMA;
        if (anonima != (dados.doadorId() == null)) {
            throw new IllegalArgumentException("A doação identificada exige um doador. A anônima não aceita vínculo.");
        }
        String observacoes = texto(dados.observacoes());
        String resumo = assinatura(dados.tipoDoador(), dados.doadorId(), valor, dados.dataRecebimento(),
                dados.formaRecebimento(), descricao, observacoes);

        // O primeiro acesso ao banco bloqueia o ator antes de ler a chave concorrente.
        Fisica ator = fisicas.buscarPorIdComBloqueio(atorId)
                .orElseThrow(() -> new ResourceNotFoundException("Responsável não encontrado."));
        var anterior = doacoes.findByRegistradoPorIdAndChaveIdempotencia(atorId, chave);
        if (anterior.isPresent()) {
            if (!anterior.get().getResumoRequisicao().equals(resumo)) {
                throw new ConflictException("A chave de idempotência já foi usada para outra doação.");
            }
            return new Registro(detalhe(anterior.get()), false);
        }

        LocalDateTime agora = LocalDateTime.now(relogio);
        if (dados.dataRecebimento().isAfter(agora.toLocalDate())) {
            throw new IllegalArgumentException("A data de recebimento não pode ser futura.");
        }
        Pessoa pessoa = anonima ? null : pessoas.findById(dados.doadorId())
                .orElseThrow(() -> new ResourceNotFoundException("Doador não encontrado."));
        if (pessoa != null && doador(pessoa).tipo() != dados.tipoDoador()) {
            throw new IllegalArgumentException("O doador não corresponde ao tipo informado.");
        }

        Caixa caixa = caixas.findById(Caixa.INSTITUCIONAL)
                .orElseThrow(() -> new IllegalStateException("Caixa institucional indisponível."));
        var doacao = doacoes.save(new DoacaoFinanceira(dados.tipoDoador(), pessoa, valor, dados.dataRecebimento(),
                dados.formaRecebimento(), descricao, observacoes, ator, agora, chave, resumo));
        movimentos.saveAndFlush(Movimento.entrada(caixa, doacao));
        return new Registro(detalhe(doacao), true);
    }

    @Transactional
    public Detalhe estornar(Long id, String justificativa, Long atorId) {
        String motivo = texto(justificativa);
        if (motivo == null) throw new IllegalArgumentException("Informe a justificativa do estorno.");
        DoacaoFinanceira doacao = doacoes.buscarComBloqueio(id).orElseThrow(DoacaoFinanceiraService::naoEncontrada);
        if (doacao.getSituacao() == Situacao.ESTORNADA) {
            throw new ConflictException("Esta doação já foi estornada.");
        }

        Movimento entrada = movimentos.findByDoacaoIdOrderByIdAsc(id).stream()
                .filter(m -> m.getNatureza() == Movimento.Natureza.ENTRADA_DOACAO)
                .findFirst().orElseThrow(() -> new IllegalStateException("Entrada financeira indisponível."));
        Fisica ator = fisicas.findById(atorId)
                .orElseThrow(() -> new ResourceNotFoundException("Responsável não encontrado."));
        movimentos.saveAndFlush(entrada.estorno(ator, LocalDateTime.now(relogio), motivo));
        doacao.confirmarEstorno();
        return detalhe(doacao);
    }

    private Detalhe detalhe(DoacaoFinanceira doacao) {
        var lancamentos = movimentos.findByDoacaoIdOrderByIdAsc(doacao.getId());
        Lancamento entrada = lancamentos.stream().filter(m -> m.getNatureza() == Movimento.Natureza.ENTRADA_DOACAO)
                .map(this::lancamento).findFirst().orElseThrow(() -> new IllegalStateException("Entrada financeira indisponível."));
        Lancamento estorno = lancamentos.stream().filter(m -> m.getNatureza() == Movimento.Natureza.ESTORNO_DOACAO)
                .map(this::lancamento).findFirst().orElse(null);
        return new Detalhe(resumo(doacao), doacao.getObservacoes(), responsavel(doacao.getRegistradoPor()),
                doacao.getDataCriacao(), entrada, estorno);
    }

    private Resumo resumo(DoacaoFinanceira d) {
        return new Resumo(d.getId(), d.getTipoDoador(), d.getDoador() == null ? null : doador(d.getDoador()),
                d.getValor().toPlainString(), d.getDataRecebimento(), d.getFormaRecebimento(), d.getDescricaoForma(), d.getSituacao());
    }

    private Doador doador(Pessoa pessoa) {
        Pessoa entidade = Hibernate.unproxy(pessoa, Pessoa.class);
        if (entidade instanceof Fisica f) return new Doador(f.getId(), f.getNome(), TipoDoador.FISICA, f.isStatus());
        if (entidade instanceof Juridica j) return new Doador(j.getId(), j.getRazaoSocial(), TipoDoador.JURIDICA, j.isStatus());
        throw new IllegalArgumentException("Tipo de doador inválido.");
    }

    private Lancamento lancamento(Movimento m) {
        return new Lancamento(m.getId(), m.getCaixa().getId(), m.getCaixa().getNome(), m.getNatureza(),
                m.getValor().toPlainString(), m.getDataMovimentacao(), m.getDataCriacao(), responsavel(m.getRegistradoPor()),
                m.getMovimentoOriginal() == null ? null : m.getMovimentoOriginal().getId(), m.getJustificativa());
    }

    private static Responsavel responsavel(Fisica ator) { return new Responsavel(ator.getId(), ator.getNome()); }
    private static ResourceNotFoundException naoEncontrada() { return new ResourceNotFoundException("Doação não encontrada."); }
    private static String texto(String valor) { return valor == null || valor.isBlank() ? null : valor.strip(); }

    private static String padrao(String busca) {
        return "%" + busca.toLowerCase(Locale.ROOT).replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }

    private static String assinatura(Object... campos) {
        StringBuilder canonico = new StringBuilder();
        for (Object campo : campos) {
            String valor = campo == null ? null : campo.toString();
            if (valor == null) canonico.append("-1:");
            else canonico.append(valor.length()).append(':').append(valor);
        }
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(canonico.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException erro) {
            throw new IllegalStateException("SHA-256 indisponível", erro);
        }
    }
}
