package br.ucsal.monitoria.discente.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Discente (aluno). Pertence obrigatoriamente a um Curso (que fica no ms-curso). */
@Entity
@Table(name = "discente")
public class Discente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String matricula;
    private String nome;
    private String email;
    private String telefone;

    /** Id do curso no ms-curso (sem chave estrangeira: outro banco). */
    private Long cursoId;

    /** Copias da sigla e da descricao do curso, usadas se o ms-curso estiver fora do ar. */
    private String cursoSigla;
    private String cursoDescricao;

    /** Login do discente no ms-autenticacao (login = matricula; criado pelo orquestrador do Gateway). */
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
    public Long getCursoId() { return cursoId; }
    public void setCursoId(Long cursoId) { this.cursoId = cursoId; }
    public String getCursoSigla() { return cursoSigla; }
    public void setCursoSigla(String cursoSigla) { this.cursoSigla = cursoSigla; }
    public String getCursoDescricao() { return cursoDescricao; }
    public void setCursoDescricao(String cursoDescricao) { this.cursoDescricao = cursoDescricao; }
    public String getLogin() { return login; }
    public void setLogin(String login) { this.login = login; }
    public LocalDateTime getDataCadastro() { return dataCadastro; }
    public void setDataCadastro(LocalDateTime dataCadastro) { this.dataCadastro = dataCadastro; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
}
