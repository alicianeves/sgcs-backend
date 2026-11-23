package br.com.centrosocial.sgcs.Models.Financeiro;

import jakarta.persistence.*;

@Entity
public class Caixa {
    public static final long INSTITUCIONAL = 1L;

    @Id
    private Long id;
    @Column(nullable = false, length = 100)
    private String nome;

    protected Caixa() { }

    public Long getId() { return id; }
    public String getNome() { return nome; }
}
