package br.ucsal.monitoria.docente.config;

import br.ucsal.monitoria.docente.exception.ErroResponse;
import br.ucsal.monitoria.docente.security.JwtAuthenticationFilter;
import br.ucsal.monitoria.docente.security.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.IOException;

/**
 * Seguranca stateless: cada requisicao traz o JWT emitido pelo ms-auth.
 * CORS e a chave do front-end ficam na API Gateway, que e a unica porta de entrada.
 */
@Configuration
@EnableMethodSecurity // habilita @PreAuthorize nos controllers
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService, ObjectMapper objectMapper)
            throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/actuator/**").permitAll()
                        // Cadastro de docente do usuario logado: usado pelo ms-disciplina e pelo front
                        .requestMatchers(HttpMethod.GET, "/api/docentes/me").authenticated()
                        // Demais operacoes de docentes: somente ADMINISTRADOR (igual ao monolito)
                        .requestMatchers("/api/**").hasRole("ADMINISTRADOR")
                        .anyRequest().denyAll())
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((req, res, e) ->
                                escreverErro(res, objectMapper, 401, "Unauthorized", "Faca login para acessar este recurso"))
                        .accessDeniedHandler((req, res, e) ->
                                escreverErro(res, objectMapper, 403, "Forbidden", "Seu perfil nao tem permissao para esta operacao")))
                .addFilterBefore(new JwtAuthenticationFilter(jwtService), UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    /** Nao ha usuarios neste servico (eles ficam no ms-auth); isto so evita a senha gerada pelo Spring Boot. */
    @Bean
    public UserDetailsService userDetailsService() {
        return login -> {
            throw new UsernameNotFoundException("Usuarios sao gerenciados pelo ms-auth");
        };
    }

    private static void escreverErro(HttpServletResponse res, ObjectMapper om, int status, String erro, String msg)
            throws IOException {
        res.setStatus(status);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        om.writeValue(res.getWriter(), ErroResponse.of(status, erro, msg));
    }
}
