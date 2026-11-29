package br.ucsal.monitoria.discente;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microservico de Discentes.
 * Ao subir, registra-se no Service Discovery (Eureka) com o nome "ms-discente".
 */
@SpringBootApplication
public class MsDiscenteApplication {

    public static void main(String[] args) {
        SpringApplication.run(MsDiscenteApplication.class, args);
    }
}
