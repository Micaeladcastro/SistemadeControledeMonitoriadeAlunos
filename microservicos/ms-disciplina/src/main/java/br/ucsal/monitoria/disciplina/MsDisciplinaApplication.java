package br.ucsal.monitoria.disciplina;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microservico de Disciplinas (as disciplinas que cada docente leciona).
 * Ao subir, registra-se no Service Discovery (Eureka) com o nome "ms-disciplina".
 */
@SpringBootApplication
public class MsDisciplinaApplication {

    public static void main(String[] args) {
        SpringApplication.run(MsDisciplinaApplication.class, args);
    }
}
