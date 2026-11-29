# ms-ies — Microserviço de IES

Parte do **Sistema de Controle de Monitoria de Alunos** (TED 2ª unidade — do monolito aos microserviços).

**Objetivo:** gerenciar as Instituições de Ensino Superior (IES) e suas Pró-Reitorias, que são a raiz da estrutura acadêmica (IES → Centro Acadêmico → Curso). As regras de negócio são as mesmas do monolito da 1ª unidade.

**Funcionalidades:**

- Cadastrar, listar, consultar e alterar IES (sigla única, 1 reitor por IES e lista de pró-reitorias com nomeado e data de nomeação)
- Inativar e ativar com motivo obrigatório, gravando o histórico (quem, quando, de/para e motivo)
- Consultar o histórico de status de uma IES
- Excluir somente IES sem histórico. Para saber se a IES tem Centros Acadêmicos, o serviço consulta o **ms-centro-academico** via Service Discovery; se tiver, retorna 422 pedindo para inativar
- Validação dos dados e erros padronizados `{status, erro, mensagem, campos?}`, iguais aos do monolito
- Segurança com o JWT emitido pelo ms-auth: leitura para qualquer usuário logado, escrita só para ADMINISTRADOR

| | |
|---|---|
| Nome no Eureka | `ms-ies` |
| Porta padrão | `8082` |
| Banco | PostgreSQL `ies_db` (porta 5433 no `docker-compose.yml`) |
| Swagger | http://localhost:8082/swagger-ui.html |

## Arquitetura

```
Front-end (Angular) ──> API Gateway (orquestrador) ──lb://ms-ies──> ms-ies ──> ies_db
                              │                                        │
                       Service Discovery (Eureka) <── registro ────────┘
                                                                       │ (excluir IES)
                                                  ms-centro-academico <┘  GET /api/centros-academicos?iesId=
```

Estrutura do código (`br.ucsal.monitoria.ies`):

```
config/      SecurityConfig, Swagger, RestClient @LoadBalanced (descoberta pelo Eureka)
security/    validação do JWT emitido pelo ms-auth
model/       entidades JPA: Ies, ProReitoria, HistoricoStatus, Status
repository/  Spring Data JPA
dto/         records de entrada (Request) e saída (Response)
service/     regras de negócio (IesService, HistoricoService)
client/      chamada ao ms-centro-academico
controller/  endpoints REST
exception/   erros padronizados
```

## Endpoints

Todos começam com `/api/ies` e exigem `Authorization: Bearer <token>`.

| Método | Rota | Quem pode | Descrição |
|---|---|---|---|
| GET | `/api/ies?status=ATIVO\|INATIVO` | logado | Lista em ordem de nome (filtro opcional) |
| GET | `/api/ies/{id}` | logado | Consulta uma IES |
| POST | `/api/ies` | ADMIN | Cadastra |
| PUT | `/api/ies/{id}` | ADMIN | Altera (as pró-reitorias enviadas substituem as anteriores) |
| PATCH | `/api/ies/{id}/inativar` | ADMIN | Inativa. Corpo: `{"motivo": "..."}` |
| PATCH | `/api/ies/{id}/ativar` | ADMIN | Ativa. Corpo: `{"motivo": "..."}` |
| GET | `/api/ies/{id}/historico` | ADMIN, COLABORADOR | Histórico de status |
| DELETE | `/api/ies/{id}` | ADMIN | Exclui (422 se houver histórico ou CA vinculado) |

Exemplo de cadastro:

```json
POST /api/ies
{
  "sigla": "UCB",
  "nome": "Universidade Catolica de Brasilia",
  "email": "contato@ucb.br",
  "telefone": "(61) 3356-9000",
  "reitor": "Reitor UCB",
  "proReitorias": [
    { "nome": "Pro-Reitoria de Graduacao", "nomeado": "Fulana de Tal", "dataNomeacao": "2025-02-01" }
  ]
}
```

Códigos de erro: `400` validação, `401` sem token, `403` sem permissão, `404` não encontrado, `409` restrição do banco, `422` regra de negócio, `503` outro microserviço fora do ar.

## Como rodar

Pré-requisitos: JDK 21 e Docker. O Eureka (porta 8761) deve estar no ar para o registro e para a consulta ao ms-centro-academico.

```bash
docker compose up -d          # sobe o PostgreSQL deste serviço (porta 5433)
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

O Flyway cria as tabelas e carrega os dados de teste: **UCSAL (id 1)** com 2 pró-reitorias e **PUC-Rio (id 2)**. O ms-centro-academico usa esses ids.

Para testar, use o arquivo `api.http` (extensão REST Client do VS Code), o Swagger ou o Postman, com um token obtido no login do ms-auth.

### Variáveis de ambiente

| Variável | Padrão | Para que serve |
|---|---|---|
| `SERVER_PORT` | `8082` | Porta HTTP |
| `DB_URL` / `DB_USER` / `DB_PASSWORD` | `jdbc:postgresql://localhost:5433/ies_db` / `monitoria` / `monitoria` | Banco do serviço |
| `EUREKA_URL` | `http://localhost:8761/eureka` | Endereço do Service Discovery |
| `JWT_SECRET` | o mesmo valor de desenvolvimento do monolito | **Precisa ser igual ao do ms-auth** |
| `CENTRO_ACADEMICO_URL` | `http://ms-centro-academico` | Nome do serviço no Eureka |

## Integração com o restante da equipe

**API Gateway (Aluno 1):** rota para este serviço.

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: ms-ies
          uri: lb://ms-ies
          predicates:
            - Path=/api/ies/**
```

A Gateway deve repassar o header `Authorization` (o Spring Cloud Gateway já faz isso por padrão).

**ms-auth (Aluno 1):** o token precisa ter o login no `subject` e a claim `perfis` com a lista de perfis (`ADMINISTRADOR`, `COLABORADOR`, `USUARIO`), assinado com o mesmo `JWT_SECRET`. É o mesmo formato do monolito.

**Outros serviços** que precisarem saber se uma IES existe ou está ativa podem chamar `GET http://ms-ies/api/ies/{id}` e ler o campo `status`.
