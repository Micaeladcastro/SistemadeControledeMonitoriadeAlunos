package br.ucsal.monitoria.centroacademico.config;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Configuration
public class RestClientConfig {

    @Bean
    @LoadBalanced
    public RestClient.Builder restClientBuilder() {
        var fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(3_000);
        fabrica.setReadTimeout(5_000);
        return RestClient.builder()
                .requestFactory(fabrica)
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
