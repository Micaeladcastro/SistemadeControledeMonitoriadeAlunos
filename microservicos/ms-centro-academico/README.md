# ms-centro-academico — Microserviço de Centros Acadêmicos

Parte do **Sistema de Controle de Monitoria de Alunos** (TED 2ª unidade — do monolito aos microserviços).

**Objetivo:** gerenciar os Centros Acadêmicos (CA), segundo nível da estrutura acadêmica (IES → CA → Curso). Todo CA pertence a uma IES, que fica no **ms-ies**; a existência e o status da IES são conferidos por chamada ao ms-ies, localizado pelo Service Discovery. As regras de negócio são as mesmas do monolito da 1ª unidade.

**Funcionalidades:**

- Cadastrar, listar (com filtro por IES e por status), consultar e alterar CAs (sigla única dentro da IES, 1 coordenador por CA)
- Só permite vincular um CA a uma IES que exista e esteja **ativa** (consulta ao ms-ies)
- Inativar e ativar com motivo obrigatório, gravando o histórico. Não permite ativar um CA cuja IES esteja inativa
- Consultar o histórico de status de um CA
- Excluir somente CA sem histórico. Para saber se há cursos ou docentes vinculados, consulta o **ms-curso** e o **ms-docente**; se houver, retorna 422 pedindo para inativar
- Listagens mostram a sigla atual da IES (uma única chamada ao ms-ies). Se o ms-ies estiver fora do ar, usam a sigla guardada no cadastro, e a listagem continua funcionando
- Validação, erros padronizados e segurança por JWT iguais aos do monolito

| | |
|---|---|
| Nome no Eureka | `ms-centro-academico` |
| Porta padrão | `8083` |
| Banco | PostgreSQL `centro_academico_db` (porta 5434 no `docker-compose.yml`) |
| Swagger | http://localhost:8083/swagger-ui.html |

## Arquitetura

```
Front-end ──> API Gateway (orquestrador) ──lb://ms-centro-academico──> ms-centro-academico ──> centro_academico_db
                    │                                                     │
             Service Discovery (Eureka) <──────── registro ───────────────┤
                                                                          ├──> ms-ies       GET /api/ies, /api/ies/{id}
                                                                          ├──> ms-curso     GET /api/cursos?centroAcademicoId=
                                                                          └──> ms-docente   GET /api/docentes?centroAcademicoId=
```

Em microserviços não existe chave estrangeira entre bancos diferentes: a tabela `centro_academico` guarda só o `ies_id` (e uma cópia da sigla), e a regra "todo CA tem 1 IES ativa" é garantida pela chamada ao ms-ies.

Estrutura do código (`br.ucsal.monitoria.centroacademico`):

```
config/      SecurityConfig, Swagger, RestClient @LoadBalanced (descoberta pelo Eureka)
security/    validação do JWT emitido pelo ms-auth
model/       entidades JPA: CentroAcademico, HistoricoStatus, Status
repository/  Spring Data JPA
dto/         records de entrada (Request), saída (Response) e IesResumoDto (resposta do ms-ies)
service/     regras de negócio (CentroAcademicoService, HistoricoService)
client/      chamadas ao ms-ies (IesClient) e ao ms-curso/ms-docente (VinculosClient)
controller/  endpoints REST
exception/   erros padronizados
```

## Endpoints

Todos começam com `/api/centros-academicos` e exigem `Authorization: Bearer <token>`.

| Método | Rota | Quem pode | Descrição |
|---|---|---|---|
| GET | `/api/centros-academicos?iesId=&status=` | logado | Lista em ordem de nome (filtros opcionais) |
| GET | `/api/centros-academicos/{id}` | logado | Consulta um CA |
| POST | `/api/centros-academicos` | ADMIN | Cadastra (IES precisa estar ativa) |
| PUT | `/api/centros-academicos/{id}` | ADMIN | Altera (trocar de IES exige a nova IES ativa) |
| PATCH | `/api/centros-academicos/{id}/inativar` | ADMIN | Inativa. Corpo: `{"motivo": "..."}` |
| PATCH | `/api/centros-academicos/{id}/ativar` | ADMIN | Ativa (IES precisa estar ativa) |
| GET | `/api/centros-academicos/{id}/historico` | ADMIN, COLABORADOR | Histórico de status |
| DELETE | `/api/centros-academicos/{id}` | ADMIN | Exclui (422 se houver histórico, curso ou docente) |

Exemplo de cadastro:

```json
POST /api/centros-academicos
{
  "sigla": "CEDU",
  "nome": "Centro de Educacao",
  "email": "cedu@ucsal.br",
  "telefone": "(71) 3203-8802",
  "coordenador": "Coordenador(a) CEDU",
  "iesId": 1
}
```

A resposta tem o mesmo formato do monolito: `id, sigla, nome, email, telefone, coordenador, iesId, iesSigla, dataCadastro, status`.

Códigos de erro: `400` validação, `401` sem token, `403` sem permissão, `404` CA ou IES não encontrado, `409` restrição do banco, `422` regra de negócio, `503` ms-ies, ms-curso ou ms-docente fora do ar.

## Como rodar

Pré-requisitos: JDK 21 e Docker. O Eureka (porta 8761) e o ms-ies devem estar no ar.

```bash
docker compose up -d          # sobe o PostgreSQL deste serviço (porta 5434)
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

O Flyway cria as tabelas e carrega os dados de teste: **CCET** (IES 1, UCSAL) e **CTC** (IES 2, PUC-Rio).

Para testar, use o arquivo `api.http` (extensão REST Client do VS Code), o Swagger ou o Postman, com um token obtido no login do ms-auth.

### Variáveis de ambiente

| Variável | Padrão | Para que serve |
|---|---|---|
| `SERVER_PORT` | `8083` | Porta HTTP |
| `DB_URL` / `DB_USER` / `DB_PASSWORD` | `jdbc:postgresql://localhost:5434/centro_academico_db` / `monitoria` / `monitoria` | Banco do serviço |
| `EUREKA_URL` | `http://localhost:8761/eureka` | Endereço do Service Discovery |
| `JWT_SECRET` | o mesmo valor de desenvolvimento do monolito | **Precisa ser igual ao do ms-auth** |
| `IES_URL` / `CURSO_URL` / `DOCENTE_URL` | `http://ms-ies` / `http://ms-curso` / `http://ms-docente` | Nomes dos serviços no Eureka |

## Integração com o restante da equipe

**API Gateway (Aluno 1):**

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: ms-centro-academico
          uri: lb://ms-centro-academico
          predicates:
            - Path=/api/centros-academicos/**
```

**ms-curso e ms-docente (Alunos 3 e 4):** para a regra de exclusão funcionar, esses serviços precisam estar registrados no Eureka com esses nomes e responder:

- `GET /api/cursos?centroAcademicoId={id}` → lista de cursos do CA (já existia no monolito)
- `GET /api/docentes?centroAcademicoId={id}` → lista de docentes do CA (**filtro novo**, precisa ser incluído no ms-docente)

Se os nomes forem outros, basta mudar `CURSO_URL` / `DOCENTE_URL`.

**Para os outros serviços:** quem precisar saber se um CA existe ou está ativo (ex.: cadastrar curso ou docente) pode chamar `GET http://ms-centro-academico/api/centros-academicos/{id}` e ler o campo `status`.
