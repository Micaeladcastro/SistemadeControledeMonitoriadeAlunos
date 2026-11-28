package br.ucsal.monitoria.gateway.orquestrador;

import br.ucsal.monitoria.gateway.security.RegrasAcesso;
import br.ucsal.monitoria.gateway.security.UsuarioToken;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.HashSet;
import java.util.Set;

/**
 * ORQUESTRADOR de Monitoria e Relatorio da Monitoria.
 *
 * O ms-monitoria e o ms-relatorio guardam os dados e as regras internas (50 minutos, mesmo semestre,
 * um relatorio por monitoria...). As regras que dependem de OUTROS microservicos sao coordenadas aqui,
 * como no monolito:
 *
 *  Cadastrar/alterar monitoria:
 *    1. o docente e o usuario logado (docenteId vem do token; o administrador informa)
 *    2. ms-disciplina  GET /api/disciplinas/{id}  -> a disciplina existe, esta ativa e e do docente
 *    3. ms-discente    GET /api/discentes/{id}    -> o discente existe e esta ativo
 *    4. ms-monitoria   POST/PUT /api/monitorias    -> grava (e aplica as regras proprias)
 *
 *  Leitura: cada um ve as suas monitorias (docente responsavel ou discente monitor); o administrador ve todas.
 *  Relatorio: somente o discente da monitoria cadastra/edita (ms-monitoria e consultado para conferir).
 */
@Service
public class OrquestradorMonitoriaService {

    private final ClienteServicos cliente;
    private final String msMonitoria;
    private final String msRelatorio;
    private final String msDisciplina;
    private final String msDiscente;

    public OrquestradorMonitoriaService(ClienteServicos cliente,
                                        @Value("${app.servicos.monitoria}") String msMonitoria,
                                        @Value("${app.servicos.relatorio}") String msRelatorio,
                                        @Value("${app.servicos.disciplina}") String msDisciplina,
                                        @Value("${app.servicos.discente}") String msDiscente) {
        this.cliente = cliente;
        this.msMonitoria = msMonitoria;
        this.msRelatorio = msRelatorio;
        this.msDisciplina = msDisciplina;
        this.msDiscente = msDiscente;
    }

    // ============================== Monitoria ==============================

    /** Lista: o administrador ve todas; o docente, as que coordena; o discente, as que e monitor. */
    public Mono<Resposta> listarMonitorias(UsuarioToken u, String query, HttpHeaders h) {
        String filtro = query == null || query.isBlank() ? "" : query;
        if (!admin(u)) {
            String meu = filtroDoUsuario(u);
            if (meu == null) {
                return Mono.just(cliente.erro(HttpStatus.FORBIDDEN, "O usuario logado nao e docente nem discente"));
            }
            filtro = (filtro.isEmpty() ? "" : filtro + "&") + meu;
        }
        return cliente.get(msMonitoria, "/api/monitorias" + (filtro.isEmpty() ? "" : "?" + filtro), h);
    }

    public Mono<Resposta> buscarMonitoria(UsuarioToken u, String id, HttpHeaders h) {
        return monitoriaVisivel(u, id, h);
    }

    public Mono<Resposta> historicoMonitoria(UsuarioToken u, String id, HttpHeaders h) {
        return monitoriaVisivel(u, id, h).flatMap(r -> r.sucesso()
                ? cliente.get(msMonitoria, "/api/monitorias/" + id + "/historico", h) : Mono.just(r));
    }

    public Mono<Resposta> criarMonitoria(UsuarioToken u, String corpo, HttpHeaders h) {
        return validarMonitoria(u, corpo, h).flatMap(v -> v instanceof Resposta erro ? Mono.just(erro)
                : cliente.chamar(HttpMethod.POST, msMonitoria, "/api/monitorias", v.toString(), h));
    }

    public Mono<Resposta> alterarMonitoria(UsuarioToken u, String id, String corpo, HttpHeaders h) {
        return monitoriaDoDocente(u, id, h).flatMap(atual -> !atual.sucesso() ? Mono.just(atual)
                : validarMonitoria(u, corpo, h).flatMap(v -> v instanceof Resposta erro ? Mono.just(erro)
                        : cliente.chamar(HttpMethod.PUT, msMonitoria, "/api/monitorias/" + id, v.toString(), h)));
    }

    /** Ativar/inativar: somente o docente responsavel (ou o administrador). */
    public Mono<Resposta> alterarStatusMonitoria(UsuarioToken u, String id, String acao, String corpo, HttpHeaders h) {
        return monitoriaDoDocente(u, id, h).flatMap(atual -> !atual.sucesso() ? Mono.just(atual)
                : cliente.chamar(HttpMethod.PATCH, msMonitoria, "/api/monitorias/" + id + "/" + acao, corpo, h));
    }

    /**
     * Confere as regras que dependem de outros servicos e devolve o corpo pronto para o ms-monitoria
     * (ObjectNode) ou uma Resposta de erro.
     */
    private Mono<Object> validarMonitoria(UsuarioToken u, String corpo, HttpHeaders h) {
        ObjectNode m = cliente.lerObjeto(corpo);
        if (m == null) {
            return Mono.just(cliente.erro(HttpStatus.BAD_REQUEST, "JSON invalido ou com valores em formato incorreto"));
        }
        if (!admin(u)) {
            if (u.docenteId() == null) {
                return Mono.just(cliente.erro(HttpStatus.FORBIDDEN, "O usuario logado nao possui cadastro de docente"));
            }
            m.put("docenteId", u.docenteId()); // o docente e preenchido automaticamente pelo usuario logado
        }
        if (!m.hasNonNull("disciplinaId") || !m.hasNonNull("discenteId") || !m.hasNonNull("docenteId")) {
            return Mono.just(m); // o ms-monitoria devolve 400 com os campos obrigatorios
        }
        long docenteId = m.get("docenteId").asLong();
        return cliente.get(msDisciplina, "/api/disciplinas/" + m.get("disciplinaId").asText(), h).flatMap(rd -> {
            if (!rd.sucesso()) {
                return Mono.just((Object) (rd.status().value() == 403
                        ? cliente.erro(HttpStatus.FORBIDDEN, "A disciplina precisa ser do proprio docente") : rd));
            }
            ObjectNode disciplina = cliente.lerObjeto(rd.corpo());
            if (disciplina == null || !"ATIVO".equals(disciplina.path("status").asText())) {
                return Mono.just((Object) cliente.erro(HttpStatus.UNPROCESSABLE_ENTITY, "A disciplina esta inativa"));
            }
            if (disciplina.path("docenteId").asLong() != docenteId) {
                return Mono.just((Object) cliente.erro(HttpStatus.UNPROCESSABLE_ENTITY,
                        "A disciplina precisa ser do docente responsavel pela monitoria"));
            }
            return cliente.get(msDiscente, "/api/discentes/" + m.get("discenteId").asText(), h).map(rs -> {
                if (!rs.sucesso()) {
                    return (Object) rs;
                }
                ObjectNode discente = cliente.lerObjeto(rs.corpo());
                if (discente == null || !"ATIVO".equals(discente.path("status").asText())) {
                    return (Object) cliente.erro(HttpStatus.UNPROCESSABLE_ENTITY, "O discente esta inativo");
                }
                return (Object) m;
            });
        });
    }

    /** A monitoria existe e o usuario e o docente responsavel (ou administrador). */
    private Mono<Resposta> monitoriaDoDocente(UsuarioToken u, String id, HttpHeaders h) {
        return cliente.get(msMonitoria, "/api/monitorias/" + id, h).map(r -> {
            if (!r.sucesso() || admin(u)) {
                return r;
            }
            ObjectNode m = cliente.lerObjeto(r.corpo());
            return m != null && u.docenteId() != null && m.path("docenteId").asLong() == u.docenteId() ? r
                    : cliente.erro(HttpStatus.FORBIDDEN, "Esta monitoria pertence a outro docente");
        });
    }

    /** A monitoria existe e o usuario pode ve-la (administrador, docente responsavel ou discente monitor). */
    private Mono<Resposta> monitoriaVisivel(UsuarioToken u, String id, HttpHeaders h) {
        return cliente.get(msMonitoria, "/api/monitorias/" + id, h).map(r -> {
            if (!r.sucesso()) {
                return r;
            }
            ObjectNode m = cliente.lerObjeto(r.corpo());
            return m != null && podeVer(u, m) ? r
                    : cliente.erro(HttpStatus.FORBIDDEN, "Voce nao tem acesso a esta monitoria");
        });
    }

    // ============================== Relatorio da monitoria ==============================

    /** Lista: o administrador ve todos; os demais, apenas os relatorios das monitorias que podem ver. */
    public Mono<Resposta> listarRelatorios(UsuarioToken u, HttpHeaders h) {
        Mono<Resposta> relatorios = cliente.get(msRelatorio, "/api/relatorios-monitoria", h);
        if (admin(u)) {
            return relatorios;
        }
        return listarMonitorias(u, null, h).flatMap(rm -> !rm.sucesso() ? Mono.just(rm) : relatorios.map(rr -> {
            if (!rr.sucesso()) {
                return rr;
            }
            Set<Long> minhas = new HashSet<>();
            JsonNode lista = cliente.lerJson(rm.corpo());
            if (lista != null) {
                lista.forEach(m -> minhas.add(m.path("id").asLong()));
            }
            ArrayNode filtrados = new com.fasterxml.jackson.databind.ObjectMapper().createArrayNode();
            JsonNode todos = cliente.lerJson(rr.corpo());
            if (todos != null) {
                todos.forEach(r -> {
                    if (minhas.contains(r.path("monitoriaId").asLong())) {
                        filtrados.add(r);
                    }
                });
            }
            return new Resposta(rr.status(), filtrados.toString());
        }));
    }

    /** GET de um relatorio (por id ou /por-monitoria/{id}): so quem pode ver a monitoria. */
    public Mono<Resposta> buscarRelatorio(UsuarioToken u, String caminho, HttpHeaders h) {
        return cliente.get(msRelatorio, "/api/relatorios-monitoria" + caminho, h).flatMap(r -> {
            ObjectNode rel = r.sucesso() ? cliente.lerObjeto(r.corpo()) : null;
            if (rel == null || admin(u)) {
                return Mono.just(r);
            }
            return monitoriaVisivel(u, rel.path("monitoriaId").asText(), h).map(m -> m.sucesso() ? r : m);
        });
    }

    /** PDF 11.1 (relatorio final): discente, docente responsavel ou administrador. */
    public Mono<Resposta> pdfFinal(UsuarioToken u, String monitoriaId, HttpHeaders h) {
        return monitoriaVisivel(u, monitoriaId, h).flatMap(m -> !m.sucesso() ? Mono.just(m)
                : cliente.get(msRelatorio, "/relatorios/monitorias/" + monitoriaId + "/final", h));
    }

    /** Cadastrar: somente o discente da monitoria. */
    public Mono<Resposta> criarRelatorio(UsuarioToken u, String corpo, HttpHeaders h) {
        ObjectNode rel = cliente.lerObjeto(corpo);
        if (rel == null || !rel.hasNonNull("monitoriaId")) {
            return cliente.chamar(HttpMethod.POST, msRelatorio, "/api/relatorios-monitoria", corpo, h);
        }
        return monitoriaDoDiscente(u, rel.get("monitoriaId").asText(), h).flatMap(m -> !m.sucesso() ? Mono.just(m)
                : cliente.chamar(HttpMethod.POST, msRelatorio, "/api/relatorios-monitoria", corpo, h));
    }

    /** Alterar, ativar ou inativar: somente o discente da monitoria (o administrador pode ativar/inativar). */
    public Mono<Resposta> alterarRelatorio(UsuarioToken u, HttpMethod metodo, String id, String sufixo, String corpo,
                                          HttpHeaders h) {
        return cliente.get(msRelatorio, "/api/relatorios-monitoria/" + id, h).flatMap(r -> {
            ObjectNode rel = r.sucesso() ? cliente.lerObjeto(r.corpo()) : null;
            if (rel == null) {
                return Mono.just(r);
            }
            Mono<Resposta> permissao = admin(u) && metodo == HttpMethod.PATCH ? Mono.just(r)
                    : monitoriaDoDiscente(u, rel.path("monitoriaId").asText(), h);
            return permissao.flatMap(p -> !p.sucesso() ? Mono.just(p)
                    : cliente.chamar(metodo, msRelatorio, "/api/relatorios-monitoria/" + id + sufixo, corpo, h));
        });
    }

    private Mono<Resposta> monitoriaDoDiscente(UsuarioToken u, String monitoriaId, HttpHeaders h) {
        return cliente.get(msMonitoria, "/api/monitorias/" + monitoriaId, h).map(r -> {
            if (r.status().value() == 404) {
                return cliente.erro(HttpStatus.UNPROCESSABLE_ENTITY, "Monitoria inexistente");
            }
            if (!r.sucesso()) {
                return r;
            }
            ObjectNode m = cliente.lerObjeto(r.corpo());
            return m != null && u.discenteId() != null && m.path("discenteId").asLong() == u.discenteId() ? r
                    : cliente.erro(HttpStatus.FORBIDDEN, "Somente o discente da monitoria pode cadastrar ou editar o relatorio");
        });
    }

    // ============================== auxiliares ==============================

    private static boolean admin(UsuarioToken u) {
        return u.perfis().contains(RegrasAcesso.ADMIN);
    }

    private static boolean podeVer(UsuarioToken u, JsonNode m) {
        return admin(u)
                || (u.docenteId() != null && m.path("docenteId").asLong() == u.docenteId())
                || (u.discenteId() != null && m.path("discenteId").asLong() == u.discenteId());
    }

    /** docenteId=X para o docente, discenteId=Y para o discente. */
    private static String filtroDoUsuario(UsuarioToken u) {
        if (u.perfis().contains(RegrasAcesso.COLABORADOR) && u.docenteId() != null) {
            return "docenteId=" + u.docenteId();
        }
        if (u.discenteId() != null) {
            return "discenteId=" + u.discenteId();
        }
        return null;
    }
}
