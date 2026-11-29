package br.ucsal.monitoria.ies.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "ies")
public class Ies {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String sigla;
    private String nome;
    private String email;
    private String telefone;

    private String reitor;

    @OneToMany(mappedBy = "ies", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<ProReitoria> proReitorias = new ArrayList<>();

    private LocalDateTime dataCadastro = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    private Status status = Status.ATIVO;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSigla() { return sigla; }
    public void setSigla(String sigla) { this.sigla = sigla; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }
    public String getReitor() { return reitor; }
    public void setReitor(String reitor) { this.reitor = reitor; }
    public List<ProReitoria> getProReitorias() { return proReitorias; }
    public void setProReitorias(List<ProReitoria> proReitorias) { this.proReitorias = proReitorias; }
    public LocalDateTime getDataCadastro() { return dataCadastro; }
    public void setDataCadastro(LocalDateTime dataCadastro) { this.dataCadastro = dataCadastro; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
}
