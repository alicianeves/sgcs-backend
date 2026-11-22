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
import jakarta.persistence.Version;

import java.time.LocalDateTime;

@Entity
@Table(name = "atendimento_restrito")
public class AtendimentoRestrito {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "contexto_criptografico", nullable = false, unique = true, length = 36, updatable = false)
    private String contextoCriptografico;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fisica_id", nullable = false, updatable = false)
    private Fisica pessoa;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tipo_id", nullable = false)
    private TipoAtendimentoRestrito tipo;

    @Column(name = "data_hora_atendimento", nullable = false)
    private LocalDateTime dataHoraAtendimento;

    @Lob
    @Column(name = "relato_criptografado", nullable = false, columnDefinition = "LONGTEXT")
    private String relatoCriptografado;

    @Lob
    @Column(name = "observacoes_criptografadas", columnDefinition = "LONGTEXT")
    private String observacoesCriptografadas;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "autor_original_id", nullable = false, updatable = false)
    private Fisica autorOriginal;

    @Column(name = "data_criacao", nullable = false, updatable = false)
    private LocalDateTime dataCriacao;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "atualizado_por_id")
    private Fisica atualizadoPor;

    @Column(name = "data_atualizacao")
    private LocalDateTime dataAtualizacao;

    @Version
    @Column(nullable = false)
    private Long versao;

    @Column(name = "chave_idempotencia", nullable = false, length = 128, updatable = false)
    private String chaveIdempotencia;

    @Column(name = "resumo_requisicao", nullable = false, length = 64, updatable = false)
    private String resumoRequisicao;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getContextoCriptografico() { return contextoCriptografico; }
    public void setContextoCriptografico(String contextoCriptografico) { this.contextoCriptografico = contextoCriptografico; }
    public Fisica getPessoa() { return pessoa; }
    public void setPessoa(Fisica pessoa) { this.pessoa = pessoa; }
    public TipoAtendimentoRestrito getTipo() { return tipo; }
    public void setTipo(TipoAtendimentoRestrito tipo) { this.tipo = tipo; }
    public LocalDateTime getDataHoraAtendimento() { return dataHoraAtendimento; }
    public void setDataHoraAtendimento(LocalDateTime dataHoraAtendimento) { this.dataHoraAtendimento = dataHoraAtendimento; }
    public String getRelatoCriptografado() { return relatoCriptografado; }
    public void setRelatoCriptografado(String relatoCriptografado) { this.relatoCriptografado = relatoCriptografado; }
    public String getObservacoesCriptografadas() { return observacoesCriptografadas; }
    public void setObservacoesCriptografadas(String observacoesCriptografadas) { this.observacoesCriptografadas = observacoesCriptografadas; }
    public Fisica getAutorOriginal() { return autorOriginal; }
    public void setAutorOriginal(Fisica autorOriginal) { this.autorOriginal = autorOriginal; }
    public LocalDateTime getDataCriacao() { return dataCriacao; }
    public void setDataCriacao(LocalDateTime dataCriacao) { this.dataCriacao = dataCriacao; }
    public Fisica getAtualizadoPor() { return atualizadoPor; }
    public void setAtualizadoPor(Fisica atualizadoPor) { this.atualizadoPor = atualizadoPor; }
    public LocalDateTime getDataAtualizacao() { return dataAtualizacao; }
    public void setDataAtualizacao(LocalDateTime dataAtualizacao) { this.dataAtualizacao = dataAtualizacao; }
    public Long getVersao() { return versao; }
    public void setVersao(Long versao) { this.versao = versao; }
    public String getChaveIdempotencia() { return chaveIdempotencia; }
    public void setChaveIdempotencia(String chaveIdempotencia) { this.chaveIdempotencia = chaveIdempotencia; }
    public String getResumoRequisicao() { return resumoRequisicao; }
    public void setResumoRequisicao(String resumoRequisicao) { this.resumoRequisicao = resumoRequisicao; }
}
