package br.ucsal.monitoria.docente.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Docente. Pertence obrigatoriamente a um Centro Academico (que fica no ms-centro-academico). */
@Entity
@Table(name = "docente")
public class Docente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String matricula;
    private String nome;
    private String email;
    private String telefone;

    /** Id do CA no ms-centro-academico (sem chave estrangeira: outro banco). */
    private Long centroAcademicoId;

    /** Copia da sigla do CA, usada se o ms-centro-academico estiver fora do ar. */
    private String centroAcademicoSigla;

    /** Login do docente no ms-autenticacao (login = matricula; o login e criado pelo orquestrador do Gateway). */
    private String login;

    private LocalDateTime dataCadastro = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    private Status status = Status.ATIVO;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getMatricula() { return matricula; }
    public void setMatricula(String matricula) { this.matricula = matricula; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }
    public Long getCentroAcademicoId() { return centroAcademicoId; }
    public void setCentroAcademicoId(Long centroAcademicoId) { this.centroAcademicoId = centroAcademicoId; }
    public String getCentroAcademicoSigla() { return centroAcademicoSigla; }
    public void setCentroAcademicoSigla(String centroAcademicoSigla) { this.centroAcademicoSigla = centroAcademicoSigla; }
    public String getLogin() { return login; }
    public void setLogin(String login) { this.login = login; }
    public LocalDateTime getDataCadastro() { return dataCadastro; }
    public void setDataCadastro(LocalDateTime dataCadastro) { this.dataCadastro = dataCadastro; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
}
