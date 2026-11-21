package br.ucsal.monitoria.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * API Gateway do Sistema de Monitoria: porta unica de entrada para o front-end.
 * - roteia cada recurso para o microservico responsavel, localizado pelo Eureka (lb://);
 * - valida o JWT, aplica as regras de acesso por perfil e repassa o usuario em headers;
 * - acumula o papel de ORQUESTRADOR nas funcionalidades que envolvem mais de um microservico
 *   (ver pacote orquestrador).
 */
@SpringBootApplication
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}
