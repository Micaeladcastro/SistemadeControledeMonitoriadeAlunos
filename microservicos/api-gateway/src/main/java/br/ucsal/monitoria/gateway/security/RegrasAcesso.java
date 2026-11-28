package br.ucsal.monitoria.gateway.security;

import org.springframework.http.HttpMethod;
import org.springframework.http.server.PathContainer;
import org.springframework.stereotype.Component;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;

import java.util.List;
import java.util.Optional;

/**
 * Autorizacao centralizada (as mesmas regras do SecurityConfig do monolito).
 * A primeira regra que casar com metodo + caminho decide quais perfis podem passar.
 * Regras finas (dono do registro, etc.) continuam dentro de cada microservico.
 */
@Component
public class RegrasAcesso {

    public static final String ADMIN = "ADMINISTRADOR";
    public static final String COLABORADOR = "COLABORADOR";
    public static final String USUARIO = "USUARIO";

    /** perfis vazio = basta estar autenticado. publica = nao exige token. */
    record Regra(HttpMethod metodo, List<PathPattern> caminhos, List<String> perfis, boolean publica) {

        boolean casa(HttpMethod m, PathContainer caminho) {
            return (metodo == null || metodo.equals(m)) && caminhos.stream().anyMatch(p -> p.matches(caminho));
        }
    }

    private final List<Regra> regras = List.of(
            publica(HttpMethod.POST, "/api/auth/login"),
            // Cadastro de docente/discente do usuario logado (usado pelo front e pelo ms-disciplina)
            regra(HttpMethod.GET, List.of(), "/api/docentes/me", "/api/discentes/me"),
            // PDF 9.1 (minhas monitorias): somente o docente
            regra(HttpMethod.GET, List.of(COLABORADOR), "/api/relatorios/minhas-monitorias"),
            regra(null, List.of(ADMIN), "/api/usuarios/**", "/api/auditoria/**", "/api/docentes/**",
                    "/api/relatorios/estrutura-academica", "/api/relatorios/docentes"),
            regra(HttpMethod.GET, List.of(), "/api/ies/**", "/api/centros-academicos/**", "/api/cursos/**"),
            regra(null, List.of(ADMIN), "/api/ies/**", "/api/centros-academicos/**", "/api/cursos/**"),
            regra(null, List.of(ADMIN, COLABORADOR), "/api/discentes/**", "/api/disciplinas/**", "/api/historico/**"),
            // ms-monitoria e ms-relatorio nao tem seguranca propria: a escrita e controlada aqui
            regra(HttpMethod.POST, List.of(ADMIN, COLABORADOR), "/api/monitorias/**"),
            regra(HttpMethod.PUT, List.of(ADMIN, COLABORADOR), "/api/monitorias/**"),
            regra(HttpMethod.PATCH, List.of(ADMIN, COLABORADOR), "/api/monitorias/**"),
            // Relatorio da monitoria: somente o discente (monitor) cadastra e edita
            regra(HttpMethod.POST, List.of(USUARIO), "/api/relatorios-monitoria/**"),
            regra(HttpMethod.PUT, List.of(USUARIO), "/api/relatorios-monitoria/**"),
            regra(HttpMethod.PATCH, List.of(USUARIO, ADMIN), "/api/relatorios-monitoria/**"),
            regra(null, List.of(), "/api/**"));

    public Optional<Regra> encontrar(HttpMethod metodo, String caminho) {
        PathContainer pc = PathContainer.parsePath(caminho);
        return regras.stream().filter(r -> r.casa(metodo, pc)).findFirst();
    }

    private static Regra publica(HttpMethod metodo, String... caminhos) {
        return new Regra(metodo, parse(caminhos), List.of(), true);
    }

    private static Regra regra(HttpMethod metodo, List<String> perfis, String... caminhos) {
        return new Regra(metodo, parse(caminhos), perfis, false);
    }

    private static List<PathPattern> parse(String... caminhos) {
        return java.util.Arrays.stream(caminhos).map(PathPatternParser.defaultInstance::parse).toList();
    }
}
