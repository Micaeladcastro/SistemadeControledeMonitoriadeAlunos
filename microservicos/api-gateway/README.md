# API Gateway + Orquestrador: Sistema de Controle de Monitoria

Porta única de entrada do sistema (Spring Cloud Gateway). O front-end Angular da 1ª unidade continua
apontando para `http://localhost:8080`, que agora é o Gateway, e **não precisa mudar nada**.

```
Front-end ──► API Gateway :8080 ──► ms-autenticacao, ms-docente, ms-discente, ...
                  │  (orquestrador)          │
                  └──────────► Service Discovery (Eureka) :8761 ◄──┘
```

## Funcionalidades

1. **Roteamento dinâmico** via Eureka (`lb://nome-do-servico`), com balanceamento de carga. Tabela em `application.yml`:

   | Caminho | Microserviço (Eureka) |
   |---|---|
   | `/api/auth/**`, `/api/usuarios/**` | `ms-autenticacao` |
   | `/api/ies/**` | `ms-ies` |
   | `/api/centros-academicos/**` | `ms-centro-academico` |
   | `/api/cursos/**` | `ms-curso` |
   | `/api/docentes/**` | `ms-docente` |
   | `/api/discentes/**` | `ms-discente` |
   | `/api/disciplinas/**` | `ms-disciplina` |
   | `/api/monitorias/**` | `ms-monitoria` (pelo orquestrador) |
   | `/api/relatorios-monitoria/**` | `ms-relatorio` (pelo orquestrador) |
   | `/api/relatorios/estrutura-academica`, `/docentes`, `/minhas-monitorias` | `ms-relatorio-gerencial` |
   | `/api/relatorios/monitorias/{id}/final` (PDF 11.1) | `ms-relatorio` (pelo orquestrador) |
   | `/api/auditoria/**` | `ms-auditoria` |
   | `/api/historico/{ENTIDADE}/{id}` | o dono do cadastro, ex.: `/api/historico/CURSO/1` vira `/api/cursos/1/historico` no `ms-curso` |

   Os nomes podem ser trocados por variável de ambiente (`MS_DOCENTE=...` etc.) ou no `app.servicos`.
2. **Segurança centralizada** (`AutenticacaoFilter`):
   - confere a `X-Frontend-Key` (regra da 1ª unidade: só o front acessa o back);
   - valida o JWT;
   - aplica as **regras de acesso por perfil** (`RegrasAcesso`, as mesmas do monolito).
3. **Repasse do usuário logado** aos microserviços em headers. Headers com esses nomes enviados pelo cliente são descartados:

   | Header | Conteúdo |
   |---|---|
   | `X-Usuario-Id`, `X-Usuario-Login` | id e login |
   | `X-Usuario-Nome` | nome, codificado em URL |
   | `X-Usuario-Perfis` | ex.: `ADMINISTRADOR,COLABORADOR` |
   | `X-Docente-Id` / `X-Discente-Id` | quando o usuário for docente/discente |
   | `X-Gateway-Key` | chave que prova que a requisição veio do Gateway |
   | `Authorization` | o token original |
4. **Orquestração** (`orquestrador/`) das funcionalidades que envolvem mais de um microserviço. Os microserviços
   respondem ao orquestrador:
   - **Cadastro de docente/discente** (`POST /api/docentes|discentes`): cria o cadastro no ms-docente/ms-discente e
     depois o login (login = matrícula) no ms-autenticacao. Se o login falhar, faz a **compensação** (inativa o cadastro).
   - **Ativar/inativar docente/discente**: altera o status e sincroniza o login (inativo perde o acesso).
   - **Monitoria** (`/api/monitorias`): o docente é preenchido com o usuário logado. Antes de gravar no ms-monitoria,
     confere no **ms-disciplina** que a disciplina existe, está ativa e é do docente, e no **ms-discente** que o
     discente está ativo. Cada um vê só as suas monitorias, e só o docente responsável altera ou inativa.
   - **Relatório da monitoria** (`/api/relatorios-monitoria`): consulta o **ms-monitoria** para garantir que só o
     discente monitor cadastra e edita. A leitura e o PDF 11.1 ficam liberados para o discente, o docente responsável
     e o administrador.
5. **Auditoria** (`AuditoriaFilter`): toda requisição a `/api/**`, inclusive as negadas, é registrada no `ms-auditoria` de forma assíncrona.
6. **CORS** centralizado (só a origem do front) e erros padronizados `{status, erro, mensagem}`,
   inclusive **503** quando um microserviço está fora do ar.
7. `GET /actuator/gateway/routes` lista as rotas ativas (útil na apresentação).

## Contrato para os microserviços do grupo

- Registrar no Eureka com o `spring.application.name` da tabela acima.
- Ler o usuário logado dos headers `X-Usuario-*`, sem validar o JWT de novo. Opcionalmente, recusar com 403 quem não tiver `X-Gateway-Key`.
- **ms-docente / ms-discente:** `POST` e `PATCH .../ativar|inativar` devem responder JSON com `id` e `matricula`.
  O campo `senhaInicial` é retirado pelo Gateway e vai para o ms-autenticacao. Não guardem senha nem usuário.

## Como rodar

```bash
./mvnw spring-boot:run      # Windows: mvnw.cmd spring-boot:run
```

Ordem de subida: **Service Discovery → microserviços → Gateway**.

| Variável | Padrão |
|---|---|
| `EUREKA_URL` | `http://localhost:8761/eureka/` |
| `JWT_SECRET` | igual ao do ms-autenticacao |
| `GATEWAY_KEY` | igual à dos microserviços |
| `FRONTEND_ORIGIN` / `FRONTEND_KEY` | `http://localhost:4200` / `monitoria-frontend-dev-key` |

Para testar sem o front, use o `teste-gateway.http` (extensão REST Client do VS Code) ou o Postman,
sempre com o header `X-Frontend-Key: monitoria-frontend-dev-key`.
