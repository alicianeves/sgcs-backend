package br.com.centrosocial.sgcs.Models.AtendimentoRestrito;

import br.com.centrosocial.sgcs.Models.Pessoa.Fisica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "auditoria_atendimento_restrito")
public class AuditoriaAtendimentoRestrito {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "atendimento_id", updatable = false)
    private AtendimentoRestrito atendimento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ator_id", nullable = false, updatable = false)
    private Fisica ator;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50, updatable = false)
    private OperacaoAuditoriaRestrita operacao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    private ResultadoAuditoriaRestrita resultado;

    @Column(name = "data_hora", nullable = false, updatable = false)
    private LocalDateTime dataHora;

    @Column(nullable = false, length = 36, updatable = false)
    private String correlacao;

    @Column(name = "codigo_resultado", length = 80, updatable = false)
    private String codigoResultado;

    @Column(name = "quantidade_resultados", updatable = false)
    private Integer quantidadeResultados;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public AtendimentoRestrito getAtendimento() { return atendimento; }
    public void setAtendimento(AtendimentoRestrito atendimento) { this.atendimento = atendimento; }
    public Fisica getAtor() { return ator; }
    public void setAtor(Fisica ator) { this.ator = ator; }
    public OperacaoAuditoriaRestrita getOperacao() { return operacao; }
    public void setOperacao(OperacaoAuditoriaRestrita operacao) { this.operacao = operacao; }
    public ResultadoAuditoriaRestrita getResultado() { return resultado; }
    public void setResultado(ResultadoAuditoriaRestrita resultado) { this.resultado = resultado; }
    public LocalDateTime getDataHora() { return dataHora; }
    public void setDataHora(LocalDateTime dataHora) { this.dataHora = dataHora; }
    public String getCorrelacao() { return correlacao; }
    public void setCorrelacao(String correlacao) { this.correlacao = correlacao; }
    public String getCodigoResultado() { return codigoResultado; }
    public void setCodigoResultado(String codigoResultado) { this.codigoResultado = codigoResultado; }
    public Integer getQuantidadeResultados() { return quantidadeResultados; }
    public void setQuantidadeResultados(Integer quantidadeResultados) { this.quantidadeResultados = quantidadeResultados; }
}
