package br.com.centrosocial.sgcs.Models.Financeiro;

import jakarta.persistence.*;
import br.com.centrosocial.sgcs.Models.Pessoa.Fisica;
import br.com.centrosocial.sgcs.Models.Pessoa.Pessoa;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "doacao_financeira")
public class DoacaoFinanceira {
    public enum TipoDoador { FISICA, JURIDICA, ANONIMA }
    public enum FormaRecebimento { PIX, DINHEIRO, TRANSFERENCIA_BANCARIA, OUTRA }
    public enum Situacao { CONFIRMADA, ESTORNADA }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15, columnDefinition = "VARCHAR(15)")
    private TipoDoador tipoDoador;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "doador_id")
    private Pessoa doador;
    @Column(nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal valor;
    @Column(nullable = false)
    private LocalDate dataRecebimento;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30, columnDefinition = "VARCHAR(30)")
    private FormaRecebimento formaRecebimento;
    @Column(length = 150)
    private String descricaoForma;
    @Column(length = 1000)
    private String observacoes;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15, columnDefinition = "VARCHAR(15)")
    private Situacao situacao;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "registrado_por_id", nullable = false)
    private Fisica registradoPor;
    @Column(nullable = false)
    private LocalDateTime dataCriacao;
    @Column(nullable = false, length = 128)
    private String chaveIdempotencia;
    @Column(nullable = false, length = 64, columnDefinition = "CHAR(64)")
    private String resumoRequisicao;

    protected DoacaoFinanceira() { }

    public DoacaoFinanceira(TipoDoador tipoDoador, Pessoa doador, BigDecimal valor, LocalDate dataRecebimento,
            FormaRecebimento formaRecebimento, String descricaoForma, String observacoes, Fisica registradoPor,
            LocalDateTime dataCriacao, String chaveIdempotencia, String resumoRequisicao) {
        this.tipoDoador = tipoDoador;
        this.doador = doador;
        this.valor = valor;
        this.dataRecebimento = dataRecebimento;
        this.formaRecebimento = formaRecebimento;
        this.descricaoForma = descricaoForma;
        this.observacoes = observacoes;
        this.situacao = Situacao.CONFIRMADA;
        this.registradoPor = registradoPor;
        this.dataCriacao = dataCriacao;
        this.chaveIdempotencia = chaveIdempotencia;
        this.resumoRequisicao = resumoRequisicao;
    }

    public void confirmarEstorno() { situacao = Situacao.ESTORNADA; }
    public Long getId() { return id; }
    public TipoDoador getTipoDoador() { return tipoDoador; }
    public Pessoa getDoador() { return doador; }
    public BigDecimal getValor() { return valor; }
    public LocalDate getDataRecebimento() { return dataRecebimento; }
    public FormaRecebimento getFormaRecebimento() { return formaRecebimento; }
    public String getDescricaoForma() { return descricaoForma; }
    public String getObservacoes() { return observacoes; }
    public Situacao getSituacao() { return situacao; }
    public Fisica getRegistradoPor() { return registradoPor; }
    public LocalDateTime getDataCriacao() { return dataCriacao; }
    public String getResumoRequisicao() { return resumoRequisicao; }
}
