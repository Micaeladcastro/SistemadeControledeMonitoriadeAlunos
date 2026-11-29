package br.ucsal.monitoria.curso.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/** Curso. Pertence obrigatoriamente a um unico Centro Academico (que fica no ms-centro-academico). */
@Entity
@Table(name = "curso")
public class Curso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String sigla;
    private String descricao;
    private String coordenador;

    /**
     * Id do CA no ms-centro-academico. Em microservicos nao existe chave estrangeira entre bancos
     * diferentes: a existencia e o status do CA sao conferidos por chamada ao ms-centro-academico.
     */
    private Long centroAcademicoId;

    /** Copias das siglas do CA e da IES no momento do cadastro, usadas se o ms-centro-academico estiver fora do ar. */
    private String centroAcademicoSigla;
    private String iesSigla;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "curso_turno", joinColumns = @JoinColumn(name = "curso_id"))
    @Column(name = "turno")
    @Enumerated(EnumType.STRING)
    private Set<Turno> turnos = new HashSet<>();

    private LocalDateTime dataCadastro = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    private Status status = Status.ATIVO;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSigla() { return sigla; }
    public void setSigla(String sigla) { this.sigla = sigla; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public String getCoordenador() { return coordenador; }
    public void setCoordenador(String coordenador) { this.coordenador = coordenador; }
    public Long getCentroAcademicoId() { return centroAcademicoId; }
    public void setCentroAcademicoId(Long centroAcademicoId) { this.centroAcademicoId = centroAcademicoId; }
    public String getCentroAcademicoSigla() { return centroAcademicoSigla; }
    public void setCentroAcademicoSigla(String centroAcademicoSigla) { this.centroAcademicoSigla = centroAcademicoSigla; }
    public String getIesSigla() { return iesSigla; }
    public void setIesSigla(String iesSigla) { this.iesSigla = iesSigla; }
    public Set<Turno> getTurnos() { return turnos; }
    public void setTurnos(Set<Turno> turnos) { this.turnos = turnos; }
    public LocalDateTime getDataCadastro() { return dataCadastro; }
    public void setDataCadastro(LocalDateTime dataCadastro) { this.dataCadastro = dataCadastro; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
}
