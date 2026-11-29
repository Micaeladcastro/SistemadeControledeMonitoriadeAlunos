package br.ucsal.monitoria.autenticacao;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microservico 01: Autenticacao e Usuarios.
 * Login (JWT), dados do usuario logado, troca de senha e gestao de usuarios/perfis.
 * Registra-se no Eureka como "ms-autenticacao" e so e acessado atraves do API Gateway.
 */
@SpringBootApplication
public class AutenticacaoApplication {

    public static void main(String[] args) {
        SpringApplication.run(AutenticacaoApplication.class, args);
    }
}
