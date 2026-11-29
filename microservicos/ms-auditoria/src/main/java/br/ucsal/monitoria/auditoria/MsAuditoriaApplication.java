package br.ucsal.monitoria.auditoria;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microservico de Auditoria (requisito 4 do monolito).
 * O API Gateway envia aqui um registro de TODA requisicao feita ao sistema (quem, o que, quando, resultado).
 * Registra-se no Eureka como "ms-auditoria".
 */
@SpringBootApplication
public class MsAuditoriaApplication {

    public static void main(String[] args) {
        SpringApplication.run(MsAuditoriaApplication.class, args);
    }
}
