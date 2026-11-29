# ms-autenticacao: Microserviço 01 (Autenticação e Usuários)

Microserviço do Sistema de Controle de Monitoria responsável pela **identidade e pelo acesso**: login com JWT,
dados do usuário logado, troca de senha e gestão de usuários e perfis (ADMINISTRADOR, COLABORADOR, USUARIO).
Foi extraído do monolito da 1ª unidade (`AuthController`, `UsuarioController`, `SecurityConfig`, `JwtService`).

- **Nome no Eureka:** `ms-autenticacao` · **Porta:** 8081 · **Banco próprio:** `monitoria_auth` (PostgreSQL + Flyway)
- Só aceita requisições vindas do **API Gateway** (header `X-Gateway-Key`). Uma chamada direta recebe 403.

## Estrutura

```
src/main/java/br/ucsal/monitoria/autenticacao
├── controller/  AuthController, UsuarioController, InternoController
├── dto/         AuthDto, UsuarioDto, InternoDto
├── model/       Usuario, Perfil
├── repository/  UsuarioRepository
├── service/     AuthService, UsuarioService
├── security/    JwtService, JwtAuthenticationFilter, GatewayOnlyFilter, UsuarioLogado
├── config/      SecurityConfig, OpenApiConfig, DataSeeder
└── exception/   erros padronizados {status, erro, mensagem, campos?}
```

## Endpoints (acessados via Gateway, em http://localhost:8080)

| Método | Rota | Quem pode |
|---|---|---|
| POST | `/api/auth/login` | público |
| GET | `/api/auth/me` | logado |
| PUT | `/api/auth/senha` | logado |
| GET/POST | `/api/usuarios` | ADMIN |
| PUT | `/api/usuarios/{id}/perfis` | ADMIN |
| PATCH | `/api/usuarios/{id}/ativar` e `/api/usuarios/{id}/inativar` | ADMIN |

**API interna** (chamada somente pelo orquestrador do Gateway, que não a expõe ao front):

| Método | Rota | Uso |
|---|---|---|
| POST | `/internal/usuarios` | cria o login de docente/discente (login = matrícula) ou acumula o perfil |
| PATCH | `/internal/usuarios/{login}/sincronizar-ativo` | o login acompanha o status do cadastro |
| GET | `/internal/usuarios/{login}` | consulta |

## Token JWT

O token leva `sub` (login), `uid`, `nome`, `perfis`, `docenteId` e `discenteId`. O Gateway valida o token com o
**mesmo segredo** (`JWT_SECRET`) e repassa esses dados aos outros microserviços em headers.

## Como rodar

```bash
# banco (uma vez)
docker run -d --name pg-auth -e POSTGRES_DB=monitoria_auth -e POSTGRES_USER=monitoria -e POSTGRES_PASSWORD=monitoria -p 5432:5432 postgres:16
./mvnw spring-boot:run      # precisa do Service Discovery rodando em :8761
```

Usuários criados automaticamente: `admin/admin123` (ADMINISTRADOR), `prof/prof123` (COLABORADOR, docenteId 1),
`aluno/aluno123` (USUARIO, discenteId 1).

| Variável | Padrão |
|---|---|
| `DB_URL` / `DB_USER` / `DB_PASSWORD` | `jdbc:postgresql://localhost:5432/monitoria_auth` / `monitoria` / `monitoria` |
| `EUREKA_URL` | `http://localhost:8761/eureka/` |
| `JWT_SECRET` | valor de dev. **Igual ao do Gateway**, com no mínimo 32 caracteres |
| `GATEWAY_KEY` | `monitoria-gateway-dev-key`. **Igual à do Gateway** |
| `ADMIN_LOGIN` / `ADMIN_PASSWORD` / `SEED_DEMO_USERS` | `admin` / `admin123` / `true` |

Swagger: http://localhost:8081/swagger-ui.html (no *Authorize*, informe o token e a `X-Gateway-Key`).
