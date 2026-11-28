package br.ucsal.monitoria.disciplina.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Registra cada ativacao/inativacao de uma Disciplina com o motivo, quem fez e quando. */
@Entity
@Table(name = "historico_status")
public class HistoricoStatus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long entidadeId;

    @Enumerated(EnumType.STRING)
    private Status statusAnterior;

    @Enumerated(EnumType.STRING)
    private Status statusNovo;

    private String motivo;
    private String usuarioLogin;
    private LocalDateTime dataHora = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getEntidadeId() { return entidadeId; }
    public void setEntidadeId(Long entidadeId) { this.entidadeId = entidadeId; }
    public Status getStatusAnterior() { return statusAnterior; }
    public void setStatusAnterior(Status statusAnterior) { this.statusAnterior = statusAnterior; }
    public Status getStatusNovo() { return statusNovo; }
    public void setStatusNovo(Status statusNovo) { this.statusNovo = statusNovo; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public String getUsuarioLogin() { return usuarioLogin; }
    public void setUsuarioLogin(String usuarioLogin) { this.usuarioLogin = usuarioLogin; }
    public LocalDateTime getDataHora() { return dataHora; }
    public void setDataHora(LocalDateTime dataHora) { this.dataHora = dataHora; }
}
