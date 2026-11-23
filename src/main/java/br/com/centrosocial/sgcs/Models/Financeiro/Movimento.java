package br.com.centrosocial.sgcs.Models.Financeiro;

import jakarta.persistence.*;
import br.com.centrosocial.sgcs.Models.Pessoa.Fisica;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
public class Movimento {
    public enum Tipo { ENTRADA, SAIDA, ESTORNO }
    public enum Origem { DOACAO_FINANCEIRA }

    public enum Natureza {
        ENTRADA_DOACAO(Tipo.ENTRADA, Origem.DOACAO_FINANCEIRA, true),
        ESTORNO_DOACAO(Tipo.ESTORNO, Origem.DOACAO_FINANCEIRA, false);

        private final Tipo tipo;
        private final Origem origem;
        private final boolean credito;

        Natureza(Tipo tipo, Origem origem, boolean credito) {
            this.tipo = tipo;
            this.origem = origem;
            this.credito = credito;
        }

        public Tipo tipo() { return tipo; }
        public Origem origem() { return origem; }
        public BigDecimal efeitoNoSaldo(BigDecimal valor) { return credito ? valor : valor.negate(); }
    }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "caixa_id", nullable = false)
    private Caixa caixa;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "doacao_id", nullable = false)
    private DoacaoFinanceira doacao;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "VARCHAR(20)")
    private Natureza natureza;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;
    @Column(nullable = false)
    private LocalDate dataMovimentacao;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "registrado_por_id", nullable = false)
    private Fisica registradoPor;
    @Column(nullable = false)
    private LocalDateTime dataCriacao;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "movimento_original_id")
    private Movimento movimentoOriginal;
    @Column(length = 1000)
    private String justificativa;

    protected Movimento() { }

    private Movimento(Caixa caixa, DoacaoFinanceira doacao, Natureza natureza, LocalDate dataMovimentacao,
            Fisica registradoPor, LocalDateTime dataCriacao, Movimento movimentoOriginal, String justificativa) {
        this.caixa = caixa;
        this.doacao = doacao;
        this.natureza = natureza;
        this.valor = doacao.getValor();
        this.dataMovimentacao = dataMovimentacao;
        this.registradoPor = registradoPor;
        this.dataCriacao = dataCriacao;
        this.movimentoOriginal = movimentoOriginal;
        this.justificativa = justificativa;
    }

    public static Movimento entrada(Caixa caixa, DoacaoFinanceira doacao) {
        return new Movimento(caixa, doacao, Natureza.ENTRADA_DOACAO, doacao.getDataRecebimento(),
                doacao.getRegistradoPor(), doacao.getDataCriacao(), null, null);
    }

    public Movimento estorno(Fisica ator, LocalDateTime agora, String motivo) {
        return new Movimento(caixa, doacao, Natureza.ESTORNO_DOACAO, agora.toLocalDate(), ator, agora, this, motivo);
    }
    public Long getId() { return id; }
    public Long getDoacaoId() { return doacao.getId(); }
    public Caixa getCaixa() { return caixa; }
    public Natureza getNatureza() { return natureza; }
    public BigDecimal getValor() { return valor; }
    public LocalDate getDataMovimentacao() { return dataMovimentacao; }
    public Fisica getRegistradoPor() { return registradoPor; }
    public LocalDateTime getDataCriacao() { return dataCriacao; }
    public Movimento getMovimentoOriginal() { return movimentoOriginal; }
    public String getJustificativa() { return justificativa; }
}
