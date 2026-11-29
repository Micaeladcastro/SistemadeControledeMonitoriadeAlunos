# ms-curso — Microserviço de Cursos

Parte do **Sistema de Controle de Monitoria de Alunos** (TED 2ª unidade — do monolito aos microserviços).

**Objetivo:** gerenciar os Cursos, terceiro nível da estrutura acadêmica (IES → Centro Acadêmico → Curso). Todo curso pertence a um Centro Acadêmico, que fica no **ms-centro-academico**; a existência e o status do CA são conferidos por chamada a esse serviço, localizado pelo Service Discovery. As regras de negócio são as mesmas do monolito da 1ª unidade.

**Funcionalidades:**

- Cadastrar, listar (com filtro por CA e por status), consultar e alterar cursos (sigla única dentro do CA, coordenador e ao menos um turno: MATUTINO, VESPERTINO, NOTURNO ou INTEGRAL)
- Só permite vincular um curso a um CA que exista e esteja **ativo** (consulta ao ms-centro-academico)
- Inativar e ativar com motivo obrigatório, gravando o histórico. Não permite ativar um curso cujo CA esteja inativo
- Consultar o histórico de status de um curso
- Excluir somente curso sem histórico. Para saber se há disciplinas ou discentes vinculados, consulta o **ms-disciplina** e o **ms-discente**; se houver, retorna 422 pedindo para inativar
- Listagens mostram as siglas atuais do CA e da IES (uma única chamada ao ms-centro-academico). Se ele estiver fora do ar, usam as siglas guardadas no cadastro, e a listagem continua funcionando
- Validação, erros padronizados e segurança por JWT iguais aos do monolito: leitura para qualquer usuário logado, escrita só para ADMINISTRADOR

| | |
|---|---|
| Nome no Eureka | `ms-curso` |
| Porta padrão | `8084` |
| Banco | PostgreSQL `curso_db` (porta 5435 no `docker-compose.yml`) |
| Swagger | http://localhost:8084/swagger-ui.html |

## Arquitetura

```
Front-end ──> API Gateway (orquestrador) ──lb://ms-curso──> ms-curso ──> curso_db
                    │                                          │
             Service Discovery (Eureka) <──── registro ────────┤
                                                               ├──> ms-centro-academico  GET /api/centros-academicos, /{id}
                                                               ├──> ms-disciplina        GET /api/disciplinas?cursoId=
                                                               └──> ms-discente          GET /api/discentes?cursoId=

ms-centro-academico ──> ms-curso   GET /api/cursos?centroAcademicoId=   (regra de exclusão do CA)
ms-disciplina       ──> ms-curso   GET /api/cursos, /api/cursos/{id}    (curso ativo e sigla)
```

Em microserviços não existe chave estrangeira entre bancos diferentes: a tabela `curso` guarda só o `centro_academico_id` (e cópias das siglas do CA e da IES), e a regra "todo curso tem 1 CA ativo" é garantida pela chamada ao ms-centro-academico.

Estrutura do código (`br.ucsal.monitoria.curso`):

```
config/      SecurityConfig, Swagger, RestClient @LoadBalanced (descoberta pelo Eureka)
security/    validação do JWT emitido pelo ms-auth
model/       entidades JPA: Curso, Turno, HistoricoStatus, Status
repository/  Spring Data JPA
dto/         records de entrada (Request), saída (Response) e CentroAcademicoResumoDto
service/     regras de negócio (CursoService, HistoricoService)
client/      chamadas ao ms-centro-academico e ao ms-disciplina/ms-discente
controller/  endpoints REST
exception/   erros padronizados
```

## Endpoints

Todos começam com `/api/cursos` e exigem `Authorization: Bearer <token>`.

| Método | Rota | Quem pode | Descrição |
|---|---|---|---|
| GET | `/api/cursos?centroAcademicoId=&status=` | logado | Lista em ordem de descrição (filtros opcionais) |
| GET | `/api/cursos/{id}` | logado | Consulta um curso |
| POST | `/api/cursos` | ADMIN | Cadastra (CA precisa estar ativo) |
| PUT | `/api/cursos/{id}` | ADMIN | Altera (trocar de CA exige o novo CA ativo) |
| PATCH | `/api/cursos/{id}/inativar` | ADMIN | Inativa. Corpo: `{"motivo": "..."}` |
| PATCH | `/api/cursos/{id}/ativar` | ADMIN | Ativa (CA precisa estar ativo) |
| GET | `/api/cursos/{id}/historico` | ADMIN, COLABORADOR | Histórico de status |
| DELETE | `/api/cursos/{id}` | ADMIN | Exclui (422 se houver histórico, disciplina ou discente) |

Exemplo de cadastro:

```json
POST /api/cursos
{
  "sigla": "SI",
  "descricao": "Bacharelado em Sistemas de Informacao",
  "centroAcademicoId": 1,
  "turnos": ["MATUTINO", "NOTURNO"],
  "coordenador": "Coordenador(a) SI"
}
```

A resposta tem o mesmo formato do monolito: `id, sigla, descricao, centroAcademicoId, centroAcademicoSigla, iesSigla, turnos, coordenador, dataCadastro, status`.

Códigos de erro: `400` validação, `401` sem token, `403` sem permissão, `404` curso ou CA não encontrado, `409` restrição do banco, `422` regra de negócio, `503` outro microserviço fora do ar.

## Como rodar

Pré-requisitos: JDK 21 e Docker. O Eureka (porta 8761) e o ms-centro-academico devem estar no ar.

```bash
docker compose up -d          # sobe o PostgreSQL deste serviço (porta 5435)
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

O Flyway cria as tabelas e carrega os dados de teste do monolito: **1 ES, 2 DIR, 3 ADS** (CA 1, CCET/UCSAL) e **4 CC, 5 ECA** (CA 2, CTC/PUC-Rio), todos com turnos MATUTINO e NOTURNO.

Para testar, use o arquivo `api.http` (extensão REST Client do VS Code), o Swagger ou o Postman, com um token obtido no login do ms-auth.

### Variáveis de ambiente

| Variável | Padrão | Para que serve |
|---|---|---|
| `SERVER_PORT` | `8084` | Porta HTTP |
| `DB_URL` / `DB_USER` / `DB_PASSWORD` | `jdbc:postgresql://localhost:5435/curso_db` / `monitoria` / `monitoria` | Banco do serviço |
| `EUREKA_URL` | `http://localhost:8761/eureka` | Endereço do Service Discovery |
| `JWT_SECRET` | o mesmo valor de desenvolvimento do monolito | **Precisa ser igual ao do ms-auth** |
| `CENTRO_ACADEMICO_URL` / `DISCIPLINA_URL` / `DISCENTE_URL` | `http://ms-centro-academico` / `http://ms-disciplina` / `http://ms-discente` | Nomes dos serviços no Eureka |

## Integração com o restante da equipe

**API Gateway (Aluno 1):**

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: ms-curso
          uri: lb://ms-curso
          predicates:
            - Path=/api/cursos/**
```

**ms-discente (Aluno 4):** para a regra de exclusão funcionar, o serviço precisa estar registrado no Eureka como `ms-discente` e responder `GET /api/discentes?cursoId={id}` com a lista de discentes do curso (**filtro novo**, que não existia no monolito). O `GET /api/disciplinas?cursoId=` já é atendido pelo ms-disciplina.

**Para os outros serviços:** quem precisar saber se um curso existe ou está ativo (ex.: cadastrar discente) pode chamar `GET http://ms-curso/api/cursos/{id}` e ler o campo `status`.
