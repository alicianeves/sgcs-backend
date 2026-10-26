package br.com.centrosocial.sgcs.Models.CestaBasica;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "cesta_basica")
public class Cesta {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String identificacao;

    @Column(length = 150)
    private String identificacaoAnterior;

    @Column(nullable = false, length = 40)
    private String chaveClassificacao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ModalidadeCesta modalidade;

    @Enumerated(EnumType.STRING)
    @Column(length = 1)
    private TamanhoCesta tamanho;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private SubtipoCesta subtipo;

    @Column(length = 500)
    private String descricao;

    @Column(length = 1000)
    private String observacoes;

    @Column(nullable = false)
    private boolean status;

    @Column(nullable = false)
    private LocalDateTime dataCriacao;

    private LocalDateTime dataInativacao;

    @OneToMany(mappedBy = "cesta", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("id ASC")
    private List<ItemCesta> itens = new ArrayList<>();

    public void substituirItens(List<ItemCesta> novosItens) {
        itens.clear();
        novosItens.forEach(item -> {
            item.setCesta(this);
            itens.add(item);
        });
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getIdentificacao() { return identificacao; }
    public void setIdentificacao(String identificacao) { this.identificacao = identificacao; }
    public String getIdentificacaoAnterior() { return identificacaoAnterior; }
    public void setIdentificacaoAnterior(String identificacaoAnterior) { this.identificacaoAnterior = identificacaoAnterior; }
    public String getChaveClassificacao() { return chaveClassificacao; }
    public void setChaveClassificacao(String chaveClassificacao) { this.chaveClassificacao = chaveClassificacao; }
    @Deprecated(forRemoval = true)
    public String getChaveIdentificacao() { return chaveClassificacao; }
    @Deprecated(forRemoval = true)
    public void setChaveIdentificacao(String chaveIdentificacao) { this.chaveClassificacao = chaveIdentificacao; }
    public ModalidadeCesta getModalidade() { return modalidade; }
    public void setModalidade(ModalidadeCesta modalidade) { this.modalidade = modalidade; }
    public TamanhoCesta getTamanho() { return tamanho; }
    public void setTamanho(TamanhoCesta tamanho) { this.tamanho = tamanho; }
    public SubtipoCesta getSubtipo() { return subtipo; }
    public void setSubtipo(SubtipoCesta subtipo) { this.subtipo = subtipo; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public String getObservacoes() { return observacoes; }
    public void setObservacoes(String observacoes) { this.observacoes = observacoes; }
    public boolean isStatus() { return status; }
    public void setStatus(boolean status) { this.status = status; }
    public LocalDateTime getDataCriacao() { return dataCriacao; }
    public void setDataCriacao(LocalDateTime dataCriacao) { this.dataCriacao = dataCriacao; }
    public LocalDateTime getDataInativacao() { return dataInativacao; }
    public void setDataInativacao(LocalDateTime dataInativacao) { this.dataInativacao = dataInativacao; }
    public List<ItemCesta> getItens() { return itens; }
}

