# ms-disciplina — Microserviço de Disciplinas

Parte do **Sistema de Controle de Monitoria de Alunos** (TED 2ª unidade — do monolito aos microserviços).

**Objetivo:** gerenciar as disciplinas que cada docente leciona. Toda disciplina pertence a um curso (no **ms-curso**) e a um docente (no **ms-docente**), que é preenchido automaticamente com o usuário logado. Cada docente só vê e altera as suas disciplinas; o administrador vê todas. As regras de negócio são as mesmas do monolito da 1ª unidade.

**Funcionalidades:**

- Cadastrar disciplinas (sigla única dentro do curso, descrição e carga horária positiva). O docente é o usuário logado, consultado no **ms-docente**; usuário sem cadastro de docente ou com cadastro inativo recebe 403
- Só permite vincular a disciplina a um curso que exista e esteja **ativo** (consulta ao ms-curso)
- Listar (administrador vê todas; colaborador só as que leciona), com filtros por curso, docente e status; consultar e alterar
- Inativar e ativar com motivo obrigatório, gravando o histórico; consultar o histórico
- Excluir somente disciplina sem histórico. Para saber se há monitorias, consulta o **ms-monitoria**; se houver, retorna 422 pedindo para inativar
- Listagens mostram a sigla atual do curso (uma única chamada ao ms-curso). Se ele estiver fora do ar, usam a sigla guardada no cadastro
- Segurança por JWT igual à do monolito: acesso para ADMINISTRADOR e COLABORADOR, com o dono do registro conferido no service

| | |
|---|---|
| Nome no Eureka | `ms-disciplina` |
| Porta padrão | `8085` |
| Banco | PostgreSQL `disciplina_db` (porta 5436 no `docker-compose.yml`) |
| Swagger | http://localhost:8085/swagger-ui.html |

## Arquitetura

```
Front-end ──> API Gateway (orquestrador) ──lb://ms-disciplina──> ms-disciplina ──> disciplina_db
                    │                                                │
             Service Discovery (Eureka) <─────── registro ───────────┤
                                                                     ├──> ms-curso      GET /api/cursos, /api/cursos/{id}
                                                                     ├──> ms-docente    GET /api/docentes/me
                                                                     └──> ms-monitoria  GET /api/monitorias?disciplinaId=

ms-curso ──> ms-disciplina   GET /api/disciplinas?cursoId=   (regra de exclusão do curso)
```

A tabela `disciplina` guarda o `curso_id` e o `docente_id` (sem chave estrangeira, porque ficam em outros bancos), além do `docente_login`. Com o login guardado, saber se a disciplina é do usuário logado é só comparar com o login do token, sem chamar outro serviço a cada requisição. O ms-docente só é consultado no cadastro.

Estrutura do código (`br.ucsal.monitoria.disciplina`):

```
config/      SecurityConfig, Swagger, RestClient @LoadBalanced (descoberta pelo Eureka)
security/    validação do JWT emitido pelo ms-auth, UsuarioLogado (login e perfis do token)
model/       entidades JPA: Disciplina, HistoricoStatus, Status
repository/  Spring Data JPA
dto/         records de entrada (Request), saída (Response), CursoResumoDto e DocenteResumoDto
service/     regras de negócio (DisciplinaService, HistoricoService)
client/      chamadas ao ms-curso, ms-docente e ms-monitoria
controller/  endpoints REST
exception/   erros padronizados
```

## Endpoints

Todos começam com `/api/disciplinas`, exigem `Authorization: Bearer <token>` e são permitidos para **ADMINISTRADOR** e **COLABORADOR**. O colaborador só acessa as disciplinas que leciona (outro docente → 403).

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/disciplinas?cursoId=&docenteId=&status=` | Lista em ordem de descrição (filtros opcionais) |
| GET | `/api/disciplinas/{id}` | Consulta uma disciplina |
| POST | `/api/disciplinas` | Cadastra; o docente é o usuário logado e o curso precisa estar ativo |
| PUT | `/api/disciplinas/{id}` | Altera (trocar de curso exige o novo curso ativo) |
| PATCH | `/api/disciplinas/{id}/inativar` | Inativa. Corpo: `{"motivo": "..."}` |
| PATCH | `/api/disciplinas/{id}/ativar` | Ativa |
| GET | `/api/disciplinas/{id}/historico` | Histórico de status |
| DELETE | `/api/disciplinas/{id}` | Exclui (422 se houver histórico ou monitoria) |

Exemplo de cadastro (logado como docente, ex.: `prof`):

```json
POST /api/disciplinas
{
  "sigla": "ARQ",
  "descricao": "Arquitetura de Software",
  "cursoId": 1,
  "cargaHoraria": 60
}
```

A resposta tem o mesmo formato do monolito: `id, sigla, descricao, cursoId, cursoSigla, cargaHoraria, docenteId, docenteNome, dataCadastro, status`.

Códigos de erro: `400` validação, `401` sem token, `403` sem permissão, disciplina de outro docente ou usuário sem cadastro de docente, `404` disciplina ou curso não encontrado, `409` restrição do banco, `422` regra de negócio, `503` outro microserviço fora do ar.

## Como rodar

Pré-requisitos: JDK 21 e Docker. O Eureka (porta 8761), o ms-curso e o ms-docente devem estar no ar.

```bash
docker compose up -d          # sobe o PostgreSQL deste serviço (porta 5436)
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

O banco começa sem disciplinas, como no monolito. Para a demonstração, faça login como `prof` / `prof123` (docente D0001) e cadastre pelo `api.http`.

### Variáveis de ambiente

| Variável | Padrão | Para que serve |
|---|---|---|
| `SERVER_PORT` | `8085` | Porta HTTP |
| `DB_URL` / `DB_USER` / `DB_PASSWORD` | `jdbc:postgresql://localhost:5436/disciplina_db` / `monitoria` / `monitoria` | Banco do serviço |
| `EUREKA_URL` | `http://localhost:8761/eureka` | Endereço do Service Discovery |
| `JWT_SECRET` | o mesmo valor de desenvolvimento do monolito | **Precisa ser igual ao do ms-auth** |
| `CURSO_URL` / `DOCENTE_URL` / `MONITORIA_URL` | `http://ms-curso` / `http://ms-docente` / `http://ms-monitoria` | Nomes dos serviços no Eureka |

## Integração com o restante da equipe

**API Gateway (Aluno 1):**

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: ms-disciplina
          uri: lb://ms-disciplina
          predicates:
            - Path=/api/disciplinas/**
```

**ms-docente (Aluno 4):** precisa responder `GET /api/docentes/me`, acessível ao perfil **COLABORADOR**, devolvendo o cadastro de docente do usuário do token: `{"id": 1, "matricula": "D0001", "nome": "...", "status": "ATIVO"}`, ou 404 se o usuário não for docente. No monolito isso era feito dentro do código (`UsuarioLogado.docente()`); agora vira esse endpoint.

**ms-monitoria (Aluno 5):** para a regra de exclusão, precisa responder `GET /api/monitorias?disciplinaId={id}` com a lista de monitorias da disciplina (**filtro novo**).

**Para os outros serviços:** o ms-monitoria pode chamar `GET http://ms-disciplina/api/disciplinas/{id}` com o token do docente para conferir que a disciplina existe, está ativa e é dele (403 se for de outro docente). É a regra "a disciplina precisa ser do próprio docente".
