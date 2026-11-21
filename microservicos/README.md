# Microserviços: API Gateway + Service Discovery + Microserviço 01

Parte da arquitetura de microserviços (TED 2ª unidade) do Sistema de Controle de Monitoria:

| Pasta | O que é | Porta | Nome no Eureka |
|---|---|---|---|
| `service-discovery/` | Eureka Server | 8761 | n/a |
| `api-gateway/` | Spring Cloud Gateway + orquestrador | 8080 | `api-gateway` |
| `ms-autenticacao/` | Microserviço 01: autenticação (JWT), usuários e perfis | 8081 | `ms-autenticacao` |

Cada pasta é um projeto Maven independente e deve ir para o **seu próprio repositório** (regra 3 do TED),
privado, compartilhado com o usuário `fcatv` e com fork liberado. Exemplo para um deles:

```bash
cd service-discovery
git init && git add . && git commit -m "Service Discovery (Eureka)"
git remote add origin https://github.com/SEU-USUARIO/monitoria-service-discovery.git
git push -u origin main
```

Subir tudo de uma vez: `docker compose up --build`. Ou rodar cada um com `./mvnw spring-boot:run`,
nesta ordem: service-discovery → ms-autenticacao (precisa de PostgreSQL com o banco `monitoria_auth`) → api-gateway.

Detalhes de cada um estão no README da pasta correspondente.
