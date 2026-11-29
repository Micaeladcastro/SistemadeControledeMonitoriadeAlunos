package br.ucsal.monitoria.discovery;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

/**
 * Service Discovery do Sistema de Monitoria.
 * Todos os componentes (API Gateway e microservicos) se registram aqui pelo nome
 * (spring.application.name), e o Gateway localiza cada um deles por esse nome (lb://nome).
 * Painel: http://localhost:8761
 */
@SpringBootApplication
@EnableEurekaServer
public class ServiceDiscoveryApplication {

    public static void main(String[] args) {
        SpringApplication.run(ServiceDiscoveryApplication.class, args);
    }
}
