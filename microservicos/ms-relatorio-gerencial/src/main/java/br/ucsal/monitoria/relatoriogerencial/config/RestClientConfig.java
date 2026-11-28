package br.ucsal.monitoria.relatoriogerencial.config;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Cliente HTTP para chamar outros microservicos.
 * Com @LoadBalanced, a URL "http://ms-disciplina" e resolvida pelo Service Discovery (Eureka):
 * o endereco real (host:porta) de cada instancia e descoberto em tempo de execucao.
 */
@Configuration
public class RestClientConfig {

    @Bean
    @LoadBalanced
    public RestClient.Builder restClientBuilder() {
        // Tempo maximo de espera: se o outro servico travar, a requisicao falha (503) em vez de ficar presa
        var fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(3_000);
        fabrica.setReadTimeout(5_000);
        return RestClient.builder()
                .requestFactory(fabrica)
                // Repassa o token do usuario para o servico chamado, que aplica as proprias regras de acesso
                .requestInterceptor((request, body, execution) -> {
                    if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
                        String token = attrs.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
                        if (token != null) {
                            request.getHeaders().set(HttpHeaders.AUTHORIZATION, token);
                        }
                    }
                    return execution.execute(request, body);
                });
    }
}
