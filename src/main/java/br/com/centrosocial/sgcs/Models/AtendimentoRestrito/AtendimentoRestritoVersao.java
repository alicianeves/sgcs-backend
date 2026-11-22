package br.com.centrosocial.sgcs.Models.AtendimentoRestrito;

import br.com.centrosocial.sgcs.Models.Pessoa.Fisica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "atendimento_restrito_versao")
public class AtendimentoRestritoVersao {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "atendimento_id", nullable = false, updatable = false)
    private AtendimentoRestrito atendimento;

    @Column(name = "numero_versao", nullable = false, updatable = false)
    private Long numeroVersao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tipo_id", nullable = false, updatable = false)
    private TipoAtendimentoRestrito tipo;

    @Column(name = "data_hora_atendimento", nullable = false, updatable = false)
    private LocalDateTime dataHoraAtendimento;

    @Lob
    @Column(name = "relato_criptografado", nullable = false, columnDefinition = "LONGTEXT", updatable = false)
    private String relatoCriptografado;

    @Lob
    @Column(name = "observacoes_criptografadas", columnDefinition = "LONGTEXT", updatable = false)
    private String observacoesCriptografadas;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "alterado_por_id", nullable = false, updatable = false)
    private Fisica alteradoPor;

    @Column(name = "data_alteracao", nullable = false, updatable = false)
    private LocalDateTime dataAlteracao;

    @Column(name = "motivo_alteracao", nullable = false, length = 500, updatable = false)
    private String motivoAlteracao;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public AtendimentoRestrito getAtendimento() { return atendimento; }
    public void setAtendimento(AtendimentoRestrito atendimento) { this.atendimento = atendimento; }
    public Long getNumeroVersao() { return numeroVersao; }
    public void setNumeroVersao(Long numeroVersao) { this.numeroVersao = numeroVersao; }
    public TipoAtendimentoRestrito getTipo() { return tipo; }
    public void setTipo(TipoAtendimentoRestrito tipo) { this.tipo = tipo; }
    public LocalDateTime getDataHoraAtendimento() { return dataHoraAtendimento; }
    public void setDataHoraAtendimento(LocalDateTime dataHoraAtendimento) { this.dataHoraAtendimento = dataHoraAtendimento; }
    public String getRelatoCriptografado() { return relatoCriptografado; }
    public void setRelatoCriptografado(String relatoCriptografado) { this.relatoCriptografado = relatoCriptografado; }
    public String getObservacoesCriptografadas() { return observacoesCriptografadas; }
    public void setObservacoesCriptografadas(String observacoesCriptografadas) { this.observacoesCriptografadas = observacoesCriptografadas; }
    public Fisica getAlteradoPor() { return alteradoPor; }
    public void setAlteradoPor(Fisica alteradoPor) { this.alteradoPor = alteradoPor; }
    public LocalDateTime getDataAlteracao() { return dataAlteracao; }
    public void setDataAlteracao(LocalDateTime dataAlteracao) { this.dataAlteracao = dataAlteracao; }
    public String getMotivoAlteracao() { return motivoAlteracao; }
    public void setMotivoAlteracao(String motivoAlteracao) { this.motivoAlteracao = motivoAlteracao; }
}
