package br.ucsal.monitoria.centroacademico.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "centro_academico")
public class CentroAcademico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String sigla;
    private String nome;
    private String email;
    private String telefone;

    private String coordenador;

    private Long iesId;

    private String iesSigla;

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
    public String getCoordenador() { return coordenador; }
    public void setCoordenador(String coordenador) { this.coordenador = coordenador; }
    public Long getIesId() { return iesId; }
    public void setIesId(Long iesId) { this.iesId = iesId; }
    public String getIesSigla() { return iesSigla; }
    public void setIesSigla(String iesSigla) { this.iesSigla = iesSigla; }
    public LocalDateTime getDataCadastro() { return dataCadastro; }
    public void setDataCadastro(LocalDateTime dataCadastro) { this.dataCadastro = dataCadastro; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
}
