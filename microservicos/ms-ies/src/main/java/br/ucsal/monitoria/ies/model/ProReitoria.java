package br.ucsal.monitoria.ies.model;

import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "pro_reitoria")
public class ProReitoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "ies_id")
    private Ies ies;

    private String nome;
    private String nomeado;
    private LocalDate dataNomeacao;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Ies getIes() { return ies; }
    public void setIes(Ies ies) { this.ies = ies; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getNomeado() { return nomeado; }
    public void setNomeado(String nomeado) { this.nomeado = nomeado; }
    public LocalDate getDataNomeacao() { return dataNomeacao; }
    public void setDataNomeacao(LocalDate dataNomeacao) { this.dataNomeacao = dataNomeacao; }
}
