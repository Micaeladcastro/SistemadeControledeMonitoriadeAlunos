package br.ucsal.monitoria.relatoriogerencial;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microservico de Relatorios Gerenciais em PDF (requisitos 5.1, 5.2 e 9.1 do monolito).
 * Nao tem banco: monta cada PDF consultando os microservicos donos dos dados (via Eureka).
 * Registra-se no Eureka como "ms-relatorio-gerencial".
 */
@SpringBootApplication
public class MsRelatorioGerencialApplication {

    public static void main(String[] args) {
        SpringApplication.run(MsRelatorioGerencialApplication.class, args);
    }
}
