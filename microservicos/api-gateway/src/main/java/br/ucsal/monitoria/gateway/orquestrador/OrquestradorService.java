package br.ucsal.monitoria.gateway.orquestrador;

import br.ucsal.monitoria.gateway.exception.ErroResponse;
import br.ucsal.monitoria.gateway.security.AutenticacaoFilter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * ORQUESTRADOR (composicao por orquestracao).
 *
 * Funcionalidades que no monolito eram uma unica transacao e agora envolvem mais de um microservico
 * sao coordenadas aqui. Os microservicos nao se chamam entre si: apenas respondem ao orquestrador.
 *
 *  Cadastrar docente/discente:
 *    1. ms-docente|ms-discente   POST /api/docentes|discentes        (grava o cadastro)
 *    2. ms-autenticacao          POST /internal/usuarios             (cria o login = matricula)
 *    -> se o passo 2 falhar, COMPENSA: inativa o cadastro criado no passo 1 (padrao Saga).
 *
 *  Ativar/Inativar docente/discente:
 *    1. ms-docente|ms-discente   PATCH /api/.../{id}/ativar|inativar
 *    2. ms-autenticacao          PATCH /internal/usuarios/{login}/sincronizar-ativo
 *       (o login acompanha o cadastro, exceto se o usuario tiver outro perfil)
 */
@Service
public class OrquestradorService {

    private static final Logger log = LoggerFactory.getLogger(OrquestradorService.class);

    private final ClienteServicos cliente;
    private final Environment env;
    private final String msAutenticacao;

    public OrquestradorService(ClienteServicos cliente, Environment env,
                               @Value("${app.servicos.autenticacao}") String msAutenticacao) {
        this.cliente = cliente;
        this.env = env;
        this.msAutenticacao = msAutenticacao;
    }

    // ============================== Cadastro ==============================

    public Mono<Resposta> cadastrar(TipoCadastro tipo, String corpo, HttpHeaders origem) {
        ObjectNode entrada = lerObjeto(corpo);
        if (entrada == null) {
            return Mono.just(erro(HttpStatus.BAD_REQUEST, "JSON invalido ou com valores em formato incorreto"));
        }
        // A senha inicial e assunto do ms-autenticacao: nao vai para o microservico de cadastro
        JsonNode senhaNode = entrada.remove("senhaInicial");
        String senhaInicial = senhaNode == null || senhaNode.isNull() ? null : senhaNode.asText();
        if (senhaInicial != null && senhaInicial.length() < 6) {
            return Mono.just(erro(HttpStatus.BAD_REQUEST, "senhaInicial deve ter no minimo 6 caracteres"));
        }

        String servico = servico(tipo);
        return chamar(HttpMethod.POST, servico, tipo.caminho, entrada.toString(), origem)
                .flatMap(cadastro -> {
                    if (!cadastro.sucesso()) {
                        return Mono.just(cadastro); // erro de validacao/regra do proprio microservico
                    }
                    ObjectNode criado = lerObjeto(cadastro.corpo());
                    if (criado == null || !criado.hasNonNull("id") || !criado.hasNonNull("matricula")) {
                        return Mono.just(erro(HttpStatus.BAD_GATEWAY,
                                servico + " nao retornou id/matricula do cadastro criado"));
                    }
                    long id = criado.get("id").asLong();
                    String matricula = criado.hasNonNull("login") ? criado.get("login").asText()
                            : criado.get("matricula").asText();

                    ObjectNode login = cliente.novoObjeto()
                            .put("login", matricula)
                            .put("nome", criado.path("nome").asText(matricula))
                            .put("perfil", tipo.perfil)
                            .put(tipo.campoId, id);
                    if (senhaInicial != null) {
                        login.put("senha", senhaInicial);
                    }

                    return chamar(HttpMethod.POST, msAutenticacao, "/internal/usuarios", login.toString(), origem)
                            .flatMap(usuario -> {
                                if (usuario.sucesso()) {
                                    criado.put("login", matricula);
                                    return Mono.just(new Resposta(cadastro.status(), criado.toString()));
                                }
                                log.warn("Falha ao criar login de {} {}: {} - compensando", tipo, matricula, usuario.corpo());
                                return compensar(tipo, servico, id, origem).thenReturn(usuario.status().is5xxServerError()
                                        ? erro(HttpStatus.SERVICE_UNAVAILABLE, "Cadastro desfeito: nao foi possivel "
                                                + "criar o login no " + msAutenticacao)
                                        : usuario);
                            });
                });
    }

    /** Compensacao (Saga): desfaz logicamente o cadastro inativando-o com motivo. */
    private Mono<Resposta> compensar(TipoCadastro tipo, String servico, long id, HttpHeaders origem) {
        String motivo = cliente.novoObjeto()
                .put("motivo", "Cadastro desfeito automaticamente: falha ao criar o login").toString();
        return chamar(HttpMethod.PATCH, servico, tipo.caminho + "/" + id + "/inativar", motivo, origem)
                .doOnNext(r -> {
                    if (!r.sucesso()) {
                        log.error("Compensacao falhou para {} id={}: {}", tipo, id, r.corpo());
                    }
                });
    }

    // ============================== Ativar / Inativar ==============================

    public Mono<Resposta> alterarStatus(TipoCadastro tipo, String id, boolean ativar, String corpo, HttpHeaders origem) {
        String servico = servico(tipo);
        String caminho = tipo.caminho + "/" + id + (ativar ? "/ativar" : "/inativar");
        return chamar(HttpMethod.PATCH, servico, caminho, corpo, origem)
                .flatMap(cadastro -> {
                    if (!cadastro.sucesso()) {
                        return Mono.just(cadastro);
                    }
                    ObjectNode atualizado = lerObjeto(cadastro.corpo());
                    if (atualizado == null || !atualizado.hasNonNull("matricula")) {
                        log.warn("{} nao retornou a matricula; login nao sincronizado", servico);
                        return Mono.just(cadastro);
                    }
                    // O login vem no cadastro (ex.: "prof"); se o servico nao informar, login = matricula
                    String login = atualizado.hasNonNull("login") ? atualizado.get("login").asText()
                            : atualizado.get("matricula").asText();
                    String sync = cliente.novoObjeto()
                            .put("perfil", tipo.perfil).put("ativo", ativar).toString();
                    return chamar(HttpMethod.PATCH, msAutenticacao, "/internal/usuarios/" + login + "/sincronizar-ativo",
                            sync, origem)
                            .map(r -> {
                                if (!r.sucesso()) {
                                    log.error("Falha ao sincronizar login {}: {}", login, r.corpo());
                                }
                                atualizado.put("login", login);
                                return new Resposta(cadastro.status(), atualizado.toString());
                            });
                });
    }

    private String servico(TipoCadastro tipo) {
        return env.getRequiredProperty("app.servicos." + tipo.chaveServico);
    }

    private Mono<Resposta> chamar(HttpMethod metodo, String servico, String caminho, String corpo, HttpHeaders origem) {
        return cliente.chamar(metodo, servico, caminho, corpo, origem);
    }

    private ObjectNode lerObjeto(String json) {
        return cliente.lerObjeto(json);
    }

    private Resposta erro(HttpStatus status, String mensagem) {
        return cliente.erro(status, mensagem);
    }
}
