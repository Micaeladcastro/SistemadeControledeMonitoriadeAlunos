# ms-docente: Microserviço de Docentes

Parte do **Sistema de Controle de Monitoria de Alunos** (TED 2ª unidade: do monolito aos microserviços).

**Objetivo:** gerenciar o cadastro de docentes. Todo docente pertence a um Centro Acadêmico (no **ms-centro-academico**), e o vínculo só é aceito se ele existir e estiver ativo.
O login do docente (login = matrícula) é criado e sincronizado pelo **orquestrador do API Gateway** no **ms-autenticacao**.

| | |
|---|---|
| Nome no Eureka | `ms-docente` |
| Porta padrão | `8086` |
| Banco | PostgreSQL `docente_db` (porta 5437 no `docker-compose.yml`) |
| Swagger | http://localhost:8086/swagger-ui.html |

## Funcionalidades

- Cadastrar, listar (filtros `?status=&centroAcademicoId=`), consultar e alterar. A matrícula é única.
- Inativar e ativar com motivo obrigatório, gravando o histórico. Não tem DELETE: docente só é inativado, como no monolito.
- `GET /api/docentes/me`: cadastro de docente do usuário logado (pelo login do token).
- Acesso: somente **ADMINISTRADOR** (o `/me` é liberado para qualquer usuário logado).
- Erros padronizados `{status, erro, mensagem, campos?}`: 400, 401, 403, 404, 409, 422, e 503 quando outro serviço está fora do ar.

## Endpoints

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/docentes?status=&centroAcademicoId=` | Lista em ordem de nome |
| GET | `/api/docentes/me` | Cadastro do usuário logado |
| GET | `/api/docentes/{id}` | Consulta |
| POST | `/api/docentes` | Cadastra. Pelo Gateway, também cria o login |
| PUT | `/api/docentes/{id}` | Altera |
| PATCH | `/api/docentes/{id}/inativar` | Inativa (corpo `{"motivo": "..."}`). Pelo Gateway, também bloqueia o login |
| PATCH | `/api/docentes/{id}/ativar` | Ativa. Pelo Gateway, também libera o login |
| GET | `/api/docentes/{id}/historico` | Histórico de status |

Exemplo de cadastro (via Gateway, em `http://localhost:8080`):

```json
POST /api/docentes
{"matricula": "D0002", "nome": "Maria Docente", "email": "maria@ucsal.br", "telefone": "(71) 99999-0003", "centroAcademicoId": 1, "senhaInicial": "maria123"}
```

## Integração

- Chama: `ms-centro-academico`: `GET /api/centros-academicos/{id}` e `GET /api/centros-academicos` (localizado pelo Eureka, repassando o token).
- É chamado por: o **ms-centro-academico** (`GET /api/docentes?centroAcademicoId=`, regra de exclusão do CA) e o **ms-disciplina** chama `GET /api/docentes/me` para descobrir o docente do usuário logado.
- Dado de teste (Flyway): `D0001` Professor Demonstracao (login `prof`), CA 1.

## Estrutura

```
src/main/java/br/ucsal/monitoria/docente
├── controller/  DocenteController
├── dto/         DocenteDto, StatusDto, resumos dos outros serviços
├── model/       Docente, HistoricoStatus, Status
├── repository/  Spring Data JPA
├── service/     DocenteService, HistoricoService
├── client/      chamadas a outros microserviços (Eureka + @LoadBalanced)
├── security/    validação do JWT emitido pelo ms-autenticacao
├── config/      SecurityConfig, Swagger, RestClient
└── exception/   erros padronizados
```

## Como rodar

```bash
docker compose up -d          # PostgreSQL deste serviço (porta 5437)
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

O Eureka (porta 8761) precisa estar no ar. O `JWT_SECRET` precisa ser igual ao do ms-autenticacao.
