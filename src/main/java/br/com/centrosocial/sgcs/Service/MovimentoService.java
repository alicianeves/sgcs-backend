package br.com.centrosocial.sgcs.Service;

import br.com.centrosocial.sgcs.Models.Financeiro.Caixa;
import br.com.centrosocial.sgcs.Models.Financeiro.DoacaoFinanceira;
import br.com.centrosocial.sgcs.Models.Financeiro.Movimento;
import br.com.centrosocial.sgcs.Models.Pessoa.Fisica;
import br.com.centrosocial.sgcs.Repository.CaixaRepository;
import br.com.centrosocial.sgcs.Repository.MovimentoRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MovimentoService {
    private final CaixaRepository caixas;
    private final MovimentoRepository movimentos;

    public MovimentoService(CaixaRepository caixas, MovimentoRepository movimentos) {
        this.caixas = caixas;
        this.movimentos = movimentos;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void registrarEntradaDoacao(DoacaoFinanceira doacao) {
        Caixa caixa = caixas.findById(Caixa.INSTITUCIONAL)
                .orElseThrow(() -> new IllegalStateException("Caixa institucional indisponível."));
        movimentos.saveAndFlush(Movimento.entrada(caixa, doacao));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void registrarEstornoDoacao(Long doacaoId, Fisica ator, LocalDateTime agora, String justificativa) {
        Movimento entrada = movimentosDaDoacao(doacaoId).stream()
                .filter(movimento -> movimento.getNatureza() == Movimento.Natureza.ENTRADA_DOACAO)
                .findFirst().orElseThrow(() -> new IllegalStateException("Entrada financeira indisponível."));
        movimentos.saveAndFlush(entrada.estorno(ator, agora, justificativa));
    }

    public List<Movimento> movimentosDaDoacao(Long doacaoId) {
        return movimentos.findByDoacaoIdOrderByIdAsc(doacaoId);
    }
}
