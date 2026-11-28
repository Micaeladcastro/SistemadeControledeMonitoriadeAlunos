package br.ucsal.monitoria.curso;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microservico de Cursos.
 * Ao subir, registra-se no Service Discovery (Eureka) com o nome "ms-curso".
 */
@SpringBootApplication
public class MsCursoApplication {

    public static void main(String[] args) {
        SpringApplication.run(MsCursoApplication.class, args);
    }
}
