package br.com.centrosocial.sgcs.Models.Agenda;

import br.com.centrosocial.sgcs.Models.Pessoa.Fisica;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "evento")
public class Evento {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(nullable = false, length = 150)
    private String tituloNormalizado;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoEvento tipo;

    @Column(length = 150)
    private String publicoAlvo;

    @Column(nullable = false)
    private LocalDate dataInicio;

    private LocalTime horarioInicio;

    @Column(nullable = false)
    private LocalDate dataFim;

    private LocalTime horarioFim;

    @Column(nullable = false)
    private boolean diaInteiro;

    @Column(length = 150)
    private String local;

    @Column(length = 1000)
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VisibilidadeEvento visibilidade;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proprietario_id", nullable = false)
    private Fisica proprietario;

    @Column(nullable = false)
    private boolean status;

    @Column(nullable = false)
    private LocalDateTime dataCriacao;

    private LocalDateTime dataInativacao;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getTituloNormalizado() { return tituloNormalizado; }
    public void setTituloNormalizado(String tituloNormalizado) { this.tituloNormalizado = tituloNormalizado; }
    public TipoEvento getTipo() { return tipo; }
    public void setTipo(TipoEvento tipo) { this.tipo = tipo; }
    public String getPublicoAlvo() { return publicoAlvo; }
    public void setPublicoAlvo(String publicoAlvo) { this.publicoAlvo = publicoAlvo; }
    public LocalDate getDataInicio() { return dataInicio; }
    public void setDataInicio(LocalDate dataInicio) { this.dataInicio = dataInicio; }
    public LocalTime getHorarioInicio() { return horarioInicio; }
    public void setHorarioInicio(LocalTime horarioInicio) { this.horarioInicio = horarioInicio; }
    public LocalDate getDataFim() { return dataFim; }
    public void setDataFim(LocalDate dataFim) { this.dataFim = dataFim; }
    public LocalTime getHorarioFim() { return horarioFim; }
    public void setHorarioFim(LocalTime horarioFim) { this.horarioFim = horarioFim; }
    public boolean isDiaInteiro() { return diaInteiro; }
    public void setDiaInteiro(boolean diaInteiro) { this.diaInteiro = diaInteiro; }
    public String getLocal() { return local; }
    public void setLocal(String local) { this.local = local; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public VisibilidadeEvento getVisibilidade() { return visibilidade; }
    public void setVisibilidade(VisibilidadeEvento visibilidade) { this.visibilidade = visibilidade; }
    public Fisica getProprietario() { return proprietario; }
    public void setProprietario(Fisica proprietario) { this.proprietario = proprietario; }
    public boolean isStatus() { return status; }
    public void setStatus(boolean status) { this.status = status; }
    public LocalDateTime getDataCriacao() { return dataCriacao; }
    public void setDataCriacao(LocalDateTime dataCriacao) { this.dataCriacao = dataCriacao; }
    public LocalDateTime getDataInativacao() { return dataInativacao; }
    public void setDataInativacao(LocalDateTime dataInativacao) { this.dataInativacao = dataInativacao; }
}
