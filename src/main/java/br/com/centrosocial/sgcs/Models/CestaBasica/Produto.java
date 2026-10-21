package br.com.centrosocial.sgcs.Models.CestaBasica;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "produto")
public class Produto {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private CategoriaProduto categoria;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_embalagem", length = 30)
    private TipoEmbalagem tipoEmbalagem;

    @Column(name = "embalagem_outra", length = 100)
    private String embalagemOutra;

    @Column(precision = 12, scale = 3)
    private BigDecimal quantidade;

    @Enumerated(EnumType.STRING)
    @Column(name = "unidade_medida", length = 20)
    private UnidadeMedida unidadeMedida;

    @Column(length = 500)
    private String descricao;

    @Column(name = "chave_identificacao", nullable = false, length = 500, unique = true)
    private String chaveIdentificacao;

    @Column(nullable = false)
    private boolean status;

    @Column(nullable = false)
    private LocalDateTime dataCriacao;

    private LocalDateTime dataInativacao;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public CategoriaProduto getCategoria() { return categoria; }
    public void setCategoria(CategoriaProduto categoria) { this.categoria = categoria; }
    public TipoEmbalagem getTipoEmbalagem() { return tipoEmbalagem; }
    public void setTipoEmbalagem(TipoEmbalagem tipoEmbalagem) { this.tipoEmbalagem = tipoEmbalagem; }
    public String getEmbalagemOutra() { return embalagemOutra; }
    public void setEmbalagemOutra(String embalagemOutra) { this.embalagemOutra = embalagemOutra; }
    public BigDecimal getQuantidade() { return quantidade; }
    public void setQuantidade(BigDecimal quantidade) { this.quantidade = quantidade; }
    public UnidadeMedida getUnidadeMedida() { return unidadeMedida; }
    public void setUnidadeMedida(UnidadeMedida unidadeMedida) { this.unidadeMedida = unidadeMedida; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public String getChaveIdentificacao() { return chaveIdentificacao; }
    public void setChaveIdentificacao(String chaveIdentificacao) { this.chaveIdentificacao = chaveIdentificacao; }
    public boolean isStatus() { return status; }
    public void setStatus(boolean status) { this.status = status; }
    public LocalDateTime getDataCriacao() { return dataCriacao; }
    public void setDataCriacao(LocalDateTime dataCriacao) { this.dataCriacao = dataCriacao; }
    public LocalDateTime getDataInativacao() { return dataInativacao; }
    public void setDataInativacao(LocalDateTime dataInativacao) { this.dataInativacao = dataInativacao; }
}
