# Sistema de Controle de Monitoria: microserviços

Arquitetura do TED da 2ª unidade, com composição por orquestração. O front-end fala só com o **API Gateway**,
e cada serviço se registra no **Eureka**.

```
Front-end ──► API Gateway :8080 (orquestrador) ──► microserviços (lb://nome)
                     │                                   │
                     └──────► Service Discovery :8761 ◄──┘ (todos se registram)
```

## Projetos

| Pasta | Nome no Eureka | Porta | Banco | Rotas no Gateway | Situação |
|---|---|---|---|---|---|
| `service-discovery/` | n/a | 8761 | n/a | n/a | ✅ |
| `api-gateway/` | `api-gateway` | 8080 | n/a | todas | ✅ |
| `ms-autenticacao/` | `ms-autenticacao` | 8081 | PostgreSQL `monitoria_auth` | `/api/auth/**`, `/api/usuarios/**` | ✅ |
| `ms-ies/` | `ms-ies` | 8082 | PostgreSQL `ies_db` | `/api/ies/**` | ✅ |
| `ms-docente/` | `ms-docente` | 8086 | PostgreSQL `docente_db` | `/api/docentes/**` | ✅ |
| `ms-discente/` | `ms-discente` | 8083 | PostgreSQL `discente_db` | `/api/discentes/**` | ✅ |
| `ms-curso/` | `ms-curso` | 8084 | PostgreSQL `curso_db` | `/api/cursos/**` | ✅ |
| `ms-disciplina/` | `ms-disciplina` | 8085 | PostgreSQL `disciplina_db` | `/api/disciplinas/**` | ✅ |
| `ms-monitoria/` | `ms-monitoria` | aleatória | H2 (arquivo local) | `/api/monitorias/**` | ✅ |
| `ms-relatorio/` | `ms-relatorio` | aleatória | H2 (arquivo local) | `/api/relatorios-monitoria/**`, `/api/relatorios/**` (PDF) | ✅ |
| (a receber) | `ms-centro-academico` | n/a | n/a | `/api/centros-academicos/**` | ⏳ usado pelo ms-curso |
| (a receber) | `ms-auditoria` | n/a | n/a | `/api/auditoria/**`, `/api/historico/**` | ⏳ |

Cada pasta é um projeto Maven independente e vai para o **seu próprio repositório** (regra 3 do TED).

## Como rodar tudo

Com Docker: `docker compose up --build` (nesta pasta).

Sem Docker para os serviços: suba nesta ordem, cada um no seu terminal, com `./mvnw spring-boot:run`:

1. `service-discovery`
2. os microserviços, em qualquer ordem
3. `api-gateway`

O PostgreSQL de cada serviço pode subir com o `docker compose up -d` da própria pasta.

## Ajustes feitos na junção

Foram mínimos, só para os serviços conversarem entre si:

| Projeto | Ajuste | Por quê |
|---|---|---|
| ms-monitoria | `spring.application.name` de `monitoria` para `ms-monitoria` | O ms-disciplina chama `http://ms-monitoria` |
| ms-monitoria | `GET /api/monitorias` aceita `?disciplinaId=`, `?discenteId=` e `?docenteId=` | Sem o filtro, o ms-disciplina recebia todas as monitorias e nunca deixava excluir nenhuma disciplina |
| ms-relatorio | `spring.application.name` de `relatorio` para `ms-relatorio`, e chama `http://ms-monitoria` | Mesmo padrão de nomes |
| ms-docente, ms-discente | **Reescritos** no padrão do ms-curso | Os originais usavam a porta 8080 (a mesma do Gateway), rotas sem `/api`, Spring Boot 4.2 com Spring Cloud SNAPSHOT, e o discente estava com o Eureka desligado e copiado do docente. Faltavam matrícula, status, ativar/inativar, `/me`, filtros, validação e segurança, sem os quais o cadastro com login, o ms-disciplina e o ms-curso não funcionavam |
| ms-docente | Porta 8082 → 8086 e banco 5433 → 5437 | O ms-ies (colega) já usava 8082/5433 |
| ms-monitoria, ms-relatorio | Adicionados `mvnw`, `Dockerfile` e `.gitignore` | Rodar igual aos outros e no docker-compose |
| api-gateway | Rotas com os nomes reais e regras de acesso para monitoria e relatório | Esses dois serviços não têm segurança própria, então o Gateway barra quem não pode escrever |
| api-gateway | `/api/relatorios/...` é reescrito para `/relatorios/...` | O PDF do ms-relatorio fica em `/relatorios/monitorias/{id}/final` |

## Testado (tudo pelo Gateway)

Rode `./teste-integracao.sh` com todos os serviços no ar: são **41 verificações**, e todas passaram.
Só o ms-centro-academico foi simulado, porque ainda não foi entregue. O script cobre:

- login e permissões por perfil;
- cadastro de IES e de curso;
- cadastro de docente e discente com criação do login, e inativar/ativar bloqueando e liberando o login;
- disciplina (chamando ms-docente e ms-curso);
- monitoria (regra dos 50 minutos e uma por semestre);
- relatório e PDF;
- regras de exclusão entre serviços (disciplina com monitoria, curso com discentes).
