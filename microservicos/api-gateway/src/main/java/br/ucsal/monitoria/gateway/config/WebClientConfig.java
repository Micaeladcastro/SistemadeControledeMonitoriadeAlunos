package br.ucsal.monitoria.gateway.config;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * WebClient usado pelo orquestrador. @LoadBalanced faz "http://ms-docente/..." ser resolvido
 * pelo Eureka (nome do servico -> instancia ativa), sem IP/porta fixos.
 */
@Configuration
public class WebClientConfig {

    @Bean
    @LoadBalanced
    public WebClient.Builder loadBalancedWebClientBuilder() {
        return WebClient.builder();
    }
}
