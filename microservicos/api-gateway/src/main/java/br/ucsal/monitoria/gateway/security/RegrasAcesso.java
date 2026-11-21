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

    /** perfis vazio = basta estar autenticado. publica = nao exige token. */
    record Regra(HttpMethod metodo, List<PathPattern> caminhos, List<String> perfis, boolean publica) {

        boolean casa(HttpMethod m, PathContainer caminho) {
            return (metodo == null || metodo.equals(m)) && caminhos.stream().anyMatch(p -> p.matches(caminho));
        }
    }

    private final List<Regra> regras = List.of(
            publica(HttpMethod.POST, "/api/auth/login"),
            regra(null, List.of(ADMIN), "/api/usuarios/**", "/api/auditoria/**", "/api/docentes/**",
                    "/api/relatorios/estrutura-academica", "/api/relatorios/docentes"),
            regra(HttpMethod.GET, List.of(), "/api/ies/**", "/api/centros-academicos/**", "/api/cursos/**"),
            regra(null, List.of(ADMIN), "/api/ies/**", "/api/centros-academicos/**", "/api/cursos/**"),
            regra(null, List.of(ADMIN, COLABORADOR), "/api/discentes/**", "/api/disciplinas/**", "/api/historico/**"),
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
