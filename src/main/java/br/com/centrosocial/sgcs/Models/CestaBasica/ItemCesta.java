package br.com.centrosocial.sgcs.Models.CestaBasica;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "item_cesta_basica", uniqueConstraints = @UniqueConstraint(
        name = "uk_item_cesta_basica_produto", columnNames = {"cesta_id", "produto_id"}))
public class ItemCesta {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cesta_id", nullable = false)
    private Cesta cesta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "produto_id", nullable = false)
    private Produto produto;

    @Column(name = "quantidade_prevista", nullable = false)
    private Integer quantidadePorCesta;

    @Column(nullable = false)
    private boolean condicionadoDisponibilidade;

    public Long getId() { return id; }
    public Cesta getCesta() { return cesta; }
    public void setCesta(Cesta cesta) { this.cesta = cesta; }
    public Produto getProduto() { return produto; }
    public void setProduto(Produto produto) { this.produto = produto; }
    public Integer getQuantidadePorCesta() { return quantidadePorCesta; }
    public void setQuantidadePorCesta(Integer quantidadePorCesta) { this.quantidadePorCesta = quantidadePorCesta; }
    public boolean isCondicionadoDisponibilidade() { return condicionadoDisponibilidade; }
    public void setCondicionadoDisponibilidade(boolean condicionadoDisponibilidade) { this.condicionadoDisponibilidade = condicionadoDisponibilidade; }
}

