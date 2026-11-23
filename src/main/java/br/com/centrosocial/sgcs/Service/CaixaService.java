package br.com.centrosocial.sgcs.Service;

import br.com.centrosocial.sgcs.Models.Financeiro.Caixa;
import br.com.centrosocial.sgcs.Models.Financeiro.Movimento;
import br.com.centrosocial.sgcs.Repository.CaixaRepository;
import br.com.centrosocial.sgcs.Repository.MovimentoRepository;
import br.com.centrosocial.sgcs.Repository.MovimentoRepository.TotalPorNatureza;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CaixaService {
    public record Item(Long id, Movimento.Origem origem, Long registroOrigemId, Movimento.Tipo natureza, String valor,
            LocalDate dataMovimentacao, LocalDateTime dataCriacao, String responsavel, Long movimentoOriginalId) { }
    public record Extrato(String nome, String saldoRegistrado, String entradas, String saidas, String estornos, List<Item> movimentos,
            int pagina, int totalPaginas, long totalMovimentos) { }

    private final CaixaRepository caixas;
    private final MovimentoRepository movimentos;

    public CaixaService(CaixaRepository caixas, MovimentoRepository movimentos) {
        this.caixas = caixas;
        this.movimentos = movimentos;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Extrato consultar(LocalDate inicio, LocalDate fim, int pagina, int tamanho) {
        if (inicio != null && fim != null && inicio.isAfter(fim)) {
            throw new IllegalArgumentException("O início do período não pode ser posterior ao fim.");
        }
        if (pagina < 0 || tamanho < 1 || tamanho > 100 || (long) pagina * tamanho > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Paginação inválida.");
        }
        Caixa caixa = caixas.findById(Caixa.INSTITUCIONAL)
                .orElseThrow(() -> new IllegalStateException("Caixa institucional indisponível."));
        var totais = movimentos.consultarTotais(caixa.getId());
        var historico = movimentos.consultarHistorico(caixa.getId(), inicio, fim, PageRequest.of(pagina, tamanho));
        BigDecimal saldo = totais.stream().map(TotalPorNatureza::efeitoNoSaldo)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new Extrato(caixa.getNome(), saldo.toPlainString(), total(totais, Movimento.Tipo.ENTRADA),
                total(totais, Movimento.Tipo.SAIDA), total(totais, Movimento.Tipo.ESTORNO),
                historico.map(this::item).getContent(), pagina, historico.getTotalPages(), historico.getTotalElements());
    }

    private static String total(List<TotalPorNatureza> totais, Movimento.Tipo tipo) {
        return totais.stream().filter(item -> item.getNatureza().tipo() == tipo).map(TotalPorNatureza::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add).toPlainString();
    }

    private Item item(Movimento movimento) {
        var natureza = movimento.getNatureza();
        var original = movimento.getMovimentoOriginal();
        return new Item(movimento.getId(), natureza.origem(), movimento.getDoacaoId(), natureza.tipo(),
                movimento.getValor().toPlainString(), movimento.getDataMovimentacao(), movimento.getDataCriacao(),
                movimento.getRegistradoPor().getNome(), original == null ? null : original.getId());
    }
}
