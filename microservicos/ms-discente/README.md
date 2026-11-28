# ms-discente: Microserviço de Discentes

Parte do **Sistema de Controle de Monitoria de Alunos** (TED 2ª unidade: do monolito aos microserviços).

**Objetivo:** gerenciar o cadastro de discentes. Todo discente pertence a um Curso (no **ms-curso**), e o vínculo só é aceito se ele existir e estiver ativo.
O login do discente (login = matrícula) é criado e sincronizado pelo **orquestrador do API Gateway** no **ms-autenticacao**.

| | |
|---|---|
| Nome no Eureka | `ms-discente` |
| Porta padrão | `8087` |
| Banco | PostgreSQL `discente_db` (porta 5438 no `docker-compose.yml`) |
| Swagger | http://localhost:8087/swagger-ui.html |

## Funcionalidades

- Cadastrar, listar (filtros `?cursoId=&status=`), consultar e alterar. A matrícula é única.
- Inativar e ativar com motivo obrigatório, gravando o histórico. Não tem DELETE: discente só é inativado, como no monolito.
- `GET /api/discentes/me`: cadastro de discente do usuário logado (pelo login do token).
- Acesso: **ADMINISTRADOR** e **COLABORADOR** (o `/me` é liberado para qualquer usuário logado).
- Erros padronizados `{status, erro, mensagem, campos?}`: 400, 401, 403, 404, 409, 422, e 503 quando outro serviço está fora do ar.

## Endpoints

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/discentes?cursoId=&status=` | Lista em ordem de nome |
| GET | `/api/discentes/me` | Cadastro do usuário logado |
| GET | `/api/discentes/{id}` | Consulta |
| POST | `/api/discentes` | Cadastra. Pelo Gateway, também cria o login |
| PUT | `/api/discentes/{id}` | Altera |
| PATCH | `/api/discentes/{id}/inativar` | Inativa (corpo `{"motivo": "..."}`). Pelo Gateway, também bloqueia o login |
| PATCH | `/api/discentes/{id}/ativar` | Ativa. Pelo Gateway, também libera o login |
| GET | `/api/discentes/{id}/historico` | Histórico de status |

Exemplo de cadastro (via Gateway, em `http://localhost:8080`):

```json
POST /api/discentes
{"matricula": "A0002", "nome": "Joao Aluno", "email": "joao@ucsal.edu.br", "telefone": "(71) 98888-0000", "cursoId": 1}
```

## Integração

- Chama: `ms-curso`: `GET /api/cursos/{id}` e `GET /api/cursos` (localizado pelo Eureka, repassando o token).
- É chamado por: o **ms-curso** chama `GET /api/discentes?cursoId=` na regra de exclusão do curso.
- Dado de teste (Flyway): `A0001` Aluno Demonstracao (login `aluno`), curso 1 (ES).

## Estrutura

```
src/main/java/br/ucsal/monitoria/discente
├── controller/  DiscenteController
├── dto/         DiscenteDto, StatusDto, resumos dos outros serviços
├── model/       Discente, HistoricoStatus, Status
├── repository/  Spring Data JPA
├── service/     DiscenteService, HistoricoService
├── client/      chamadas a outros microserviços (Eureka + @LoadBalanced)
├── security/    validação do JWT emitido pelo ms-autenticacao
├── config/      SecurityConfig, Swagger, RestClient
└── exception/   erros padronizados
```

## Como rodar

```bash
docker compose up -d          # PostgreSQL deste serviço (porta 5438)
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

O Eureka (porta 8761) precisa estar no ar. O `JWT_SECRET` precisa ser igual ao do ms-autenticacao.
