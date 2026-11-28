package br.ucsal.monitoria.disciplina.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Disciplina lecionada por um docente. Pertence obrigatoriamente a um unico curso (que fica no ms-curso). */
@Entity
@Table(name = "disciplina")
public class Disciplina {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String sigla;
    private String descricao;
    private Integer cargaHoraria;

    /** Id do curso no ms-curso (sem chave estrangeira: outro banco). */
    private Long cursoId;

    /** Copia da sigla do curso, usada se o ms-curso estiver fora do ar. */
    private String cursoSigla;

    /** Docente que leciona a disciplina (quem a cadastrou), vindo do ms-docente. */
    private Long docenteId;
    private String docenteNome;

    /** Login do docente (o mesmo do token), usado para saber se a disciplina e dele sem chamar outro servico. */
    private String docenteLogin;

    private LocalDateTime dataCadastro = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    private Status status = Status.ATIVO;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSigla() { return sigla; }
    public void setSigla(String sigla) { this.sigla = sigla; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public Integer getCargaHoraria() { return cargaHoraria; }
    public void setCargaHoraria(Integer cargaHoraria) { this.cargaHoraria = cargaHoraria; }
    public Long getCursoId() { return cursoId; }
    public void setCursoId(Long cursoId) { this.cursoId = cursoId; }
    public String getCursoSigla() { return cursoSigla; }
    public void setCursoSigla(String cursoSigla) { this.cursoSigla = cursoSigla; }
    public Long getDocenteId() { return docenteId; }
    public void setDocenteId(Long docenteId) { this.docenteId = docenteId; }
    public String getDocenteNome() { return docenteNome; }
    public void setDocenteNome(String docenteNome) { this.docenteNome = docenteNome; }
    public String getDocenteLogin() { return docenteLogin; }
    public void setDocenteLogin(String docenteLogin) { this.docenteLogin = docenteLogin; }
    public LocalDateTime getDataCadastro() { return dataCadastro; }
    public void setDataCadastro(LocalDateTime dataCadastro) { this.dataCadastro = dataCadastro; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
}
