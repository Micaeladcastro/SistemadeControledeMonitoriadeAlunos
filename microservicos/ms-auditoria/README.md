# ms-auditoria: Microserviço de Auditoria

Parte do **Sistema de Controle de Monitoria de Alunos** (TED 2ª unidade). É um microserviço extra (regra 8 do TED),
extraído do requisito 4 do monolito: "registrar todas as ações executadas no sistema".

**Objetivo:** guardar e consultar o log de **todas as requisições** feitas ao sistema: quem fez, o que fez, qual
microserviço atendeu, quando e o resultado. O **API Gateway** envia um registro por requisição, inclusive logins e
acessos negados (401/403).

| | |
|---|---|
| Nome no Eureka | `ms-auditoria` |
| Porta padrão | `8088` |
| Banco | PostgreSQL `auditoria_db` (porta 5439 no `docker-compose.yml`) |
| Swagger | http://localhost:8088/swagger-ui.html |

## Endpoints

| Método | Rota | Quem pode | Descrição |
|---|---|---|---|
| GET | `/api/auditoria?usuario=&page=&size=` | ADMINISTRADOR | Logs paginados, do mais recente para o mais antigo (filtro opcional por usuário). Mesmo formato do monolito |
| POST | `/internal/logs` | somente o API Gateway (`X-Gateway-Key`) | Grava um registro: `usuarioLogin, metodo, uri, acao, statusHttp, ip` |

O campo `acao` guarda qual rota do Gateway (qual microserviço) atendeu a requisição, por exemplo `curso`,
`docente` ou `orquestrador`.

## Como funciona

```
Front-end ──► API Gateway ──► microserviço
                  │
                  └── (assíncrono, depois da resposta) ──► ms-auditoria  POST /internal/logs
```

O envio é assíncrono. Se o ms-auditoria estiver fora do ar, o usuário não percebe nada: só aquele registro se perde.

## Estrutura

```
controller/  AuditoriaController     dto/      LogAuditoriaDto
model/       LogAuditoria            service/  AuditoriaService
repository/  LogAuditoriaRepository  security/ JWT + GatewayKeyFilter
config/      SecurityConfig, Swagger exception/ erros padronizados
```

## Como rodar

```bash
docker compose up -d          # PostgreSQL deste serviço (porta 5439)
./mvnw spring-boot:run
```
