package br.ucsal.monitoria.auditoria.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Um registro de auditoria: quem fez, o que fez (metodo + caminho), em qual servico, quando e o resultado. */
@Entity
@Table(name = "log_auditoria")
public class LogAuditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String usuarioLogin;
    private String metodo;
    private String uri;
    /** Microservico (rota do Gateway) que atendeu a requisicao. */
    private String acao;
    private Integer statusHttp;
    private String ip;
    private LocalDateTime dataHora = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsuarioLogin() { return usuarioLogin; }
    public void setUsuarioLogin(String usuarioLogin) { this.usuarioLogin = usuarioLogin; }
    public String getMetodo() { return metodo; }
    public void setMetodo(String metodo) { this.metodo = metodo; }
    public String getUri() { return uri; }
    public void setUri(String uri) { this.uri = uri; }
    public String getAcao() { return acao; }
    public void setAcao(String acao) { this.acao = acao; }
    public Integer getStatusHttp() { return statusHttp; }
    public void setStatusHttp(Integer statusHttp) { this.statusHttp = statusHttp; }
    public String getIp() { return ip; }
    public void setIp(String ip) { this.ip = ip; }
    public LocalDateTime getDataHora() { return dataHora; }
    public void setDataHora(LocalDateTime dataHora) { this.dataHora = dataHora; }
}
