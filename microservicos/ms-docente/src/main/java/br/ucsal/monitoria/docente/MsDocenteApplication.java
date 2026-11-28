package br.ucsal.monitoria.docente;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microservico de Docentes.
 * Ao subir, registra-se no Service Discovery (Eureka) com o nome "ms-docente".
 */
@SpringBootApplication
public class MsDocenteApplication {

    public static void main(String[] args) {
        SpringApplication.run(MsDocenteApplication.class, args);
    }
}
