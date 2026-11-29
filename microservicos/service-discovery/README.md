# Service Discovery (Eureka): Sistema de Controle de Monitoria

Servidor **Eureka** (Spring Cloud Netflix) da arquitetura de microserviços do sistema de monitoria.

## Objetivo

Ser o catálogo central de serviços. O API Gateway e todos os microserviços se registram aqui pelo nome
(`spring.application.name`). Assim, um serviço localiza outro pelo nome, e não por IP e porta fixos
(baixo acoplamento, com várias instâncias e balanceamento de carga).

## Funcionalidades

- Servidor Eureka (`@EnableEurekaServer`) na porta **8761**.
- Registro de todos os recursos do projeto: `api-gateway`, `ms-autenticacao` e os demais microserviços.
- Heartbeat: instâncias que param de responder saem do registro (self-preservation desligado para a apresentação).
- Consulta por nome, usada pelo Gateway nas rotas `lb://nome-do-servico`.
- Painel web em http://localhost:8761 mostrando os serviços ativos.

## Como rodar

```bash
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
```

Ou com Docker: `docker build -t monitoria-service-discovery . && docker run -p 8761:8761 monitoria-service-discovery`

**Ordem de subida do sistema:** 1) Service Discovery → 2) microserviços → 3) API Gateway.

## Como um microserviço se registra

`pom.xml`:

```xml
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
</dependency>
```

`application.yml`:

```yaml
spring:
  application:
    name: ms-docente          # nome usado pelo Gateway (lb://ms-docente)
eureka:
  client:
    service-url:
      defaultZone: ${EUREKA_URL:http://localhost:8761/eureka/}
  instance:
    prefer-ip-address: true
```
