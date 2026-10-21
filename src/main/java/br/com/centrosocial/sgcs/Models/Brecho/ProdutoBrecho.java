package br.com.centrosocial.sgcs.Models.Brecho;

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
@Table(name = "produto_brecho")
public class ProdutoBrecho {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CategoriaProdutoBrecho categoria;

    @Column(name = "quantidade_recebida", nullable = false)
    private Integer quantidadeRecebida;

    @Column(length = 50)
    private String tamanho;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_conservacao", length = 20)
    private EstadoConservacaoProdutoBrecho estadoConservacao;

    @Column(length = 500)
    private String descricao;

    @Column(name = "valor_sugerido", precision = 12, scale = 2)
    private BigDecimal valorSugerido;

    @Column(nullable = false)
    private boolean status;

    @Column(name = "data_criacao", nullable = false)
    private LocalDateTime dataCriacao;

    @Column(name = "data_inativacao")
    private LocalDateTime dataInativacao;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public CategoriaProdutoBrecho getCategoria() { return categoria; }
    public void setCategoria(CategoriaProdutoBrecho categoria) { this.categoria = categoria; }
    public Integer getQuantidadeRecebida() { return quantidadeRecebida; }
    public void setQuantidadeRecebida(Integer quantidadeRecebida) { this.quantidadeRecebida = quantidadeRecebida; }
    public String getTamanho() { return tamanho; }
    public void setTamanho(String tamanho) { this.tamanho = tamanho; }
    public EstadoConservacaoProdutoBrecho getEstadoConservacao() { return estadoConservacao; }
    public void setEstadoConservacao(EstadoConservacaoProdutoBrecho estadoConservacao) { this.estadoConservacao = estadoConservacao; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public BigDecimal getValorSugerido() { return valorSugerido; }
    public void setValorSugerido(BigDecimal valorSugerido) { this.valorSugerido = valorSugerido; }
    public boolean isStatus() { return status; }
    public void setStatus(boolean status) { this.status = status; }
    public LocalDateTime getDataCriacao() { return dataCriacao; }
    public void setDataCriacao(LocalDateTime dataCriacao) { this.dataCriacao = dataCriacao; }
    public LocalDateTime getDataInativacao() { return dataInativacao; }
    public void setDataInativacao(LocalDateTime dataInativacao) { this.dataInativacao = dataInativacao; }
}
