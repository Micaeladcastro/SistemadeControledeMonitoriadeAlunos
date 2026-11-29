# Sistema de Controle de Monitoria: microserviços

TED da 2ª unidade: a arquitetura deixa de ser monolítica e passa a ser de **microserviços com composição por
orquestração**. O front-end da 1ª unidade fala só com o **API Gateway**, que acumula o papel de **orquestrador**,
e todos os serviços se registram no **Service Discovery (Eureka)**.

```
                                   ┌──────────────► Service Discovery (Eureka) :8761 ◄───────────┐
                                   │                 (todos os serviços se registram)             │
Front-end / Postman ──► API Gateway :8080 ──┬──► ms-autenticacao   ms-ies        ms-centro-academico
                        (orquestrador)      ├──► ms-curso          ms-docente    ms-discente
                                            ├──► ms-disciplina     ms-monitoria  ms-relatorio
                                            └──► ms-auditoria      ms-relatorio-gerencial
```

## Projetos (13 repositórios)

| Pasta | Nome no Eureka | Porta | Banco | Rotas no Gateway |
|---|---|---|---|---|
| `service-discovery/` | n/a | 8761 | n/a | n/a |
| `api-gateway/` | `api-gateway` | **8080** | n/a | todas |
| `ms-autenticacao/` | `ms-autenticacao` | 8081 | `monitoria_auth` | `/api/auth/**`, `/api/usuarios/**` |
| `ms-ies/` | `ms-ies` | 8082 | `ies_db` | `/api/ies/**` |
| `ms-centro-academico/` | `ms-centro-academico` | 8083 | `centro_academico_db` | `/api/centros-academicos/**` |
| `ms-curso/` | `ms-curso` | 8084 | `curso_db` | `/api/cursos/**` |
| `ms-disciplina/` | `ms-disciplina` | 8085 | `disciplina_db` | `/api/disciplinas/**` |
| `ms-docente/` | `ms-docente` | 8086 | `docente_db` | `/api/docentes/**` |
| `ms-discente/` | `ms-discente` | 8087 | `discente_db` | `/api/discentes/**` |
| `ms-auditoria/` | `ms-auditoria` | 8088 | `auditoria_db` | `/api/auditoria/**` |
| `ms-relatorio-gerencial/` | `ms-relatorio-gerencial` | 8089 | n/a | `/api/relatorios/estrutura-academica`, `/docentes`, `/minhas-monitorias` |
| `ms-monitoria/` | `ms-monitoria` | aleatória | H2 local | `/api/monitorias/**` |
| `ms-relatorio/` | `ms-relatorio` | aleatória | H2 local | `/api/relatorios-monitoria/**`, `/api/relatorios/monitorias/{id}/final` |

Cada pasta é um projeto Maven independente, com **controller, dto, model, repository e service**, e vai para o
**seu próprio repositório** (regra 3).

## Regras do TED: como foram atendidas

| Regra do cenário | Como está |
|---|---|
| Composição por **orquestração**, com o Gateway como orquestrador | `api-gateway/.../orquestrador/`: cadastro de docente/discente com criação do login (e compensação), monitoria validada no ms-disciplina e no ms-discente, relatório validado no ms-monitoria |
| **Service Discovery** registrando todos os recursos | Os 12 serviços se registram no Eureka, e o Gateway e os serviços se chamam pelo nome (`lb://`) |
| Mínimo de 1 Gateway, 1 Service Discovery e 4 microserviços | 1 Gateway, 1 Eureka e **11 microserviços** |
| Front-end da 1ª unidade passa a apontar para o Gateway | O Gateway usa a porta **8080** e as mesmas rotas `/api/...` do monolito, então o front não muda |
| **Todas** as funcionalidades da 1ª unidade mantidas | Cadastros, regras de negócio, login/perfis, histórico (`/api/historico/{ENTIDADE}/{id}`), auditoria e os 4 PDFs (5.1, 5.2, 9.1, 11.1). Veja `teste-integracao.sh` |
| Alta coesão e baixo acoplamento | Um serviço por cadastro, cada um com o **seu banco**, sem chave estrangeira entre bancos. A integração é por HTTP e Eureka |
| Microserviços extras permitidos (auditoria, segurança...) | `ms-autenticacao` (segurança), `ms-auditoria` (log) e `ms-relatorio-gerencial` (PDFs) |
| Um repositório por projeto | Um zip por pasta em `entrega/` |

## Como rodar tudo

**Com Docker (recomendado):** `docker compose up --build` nesta pasta. Depois que tudo subir, **espere cerca de
1 minuto**: cada serviço leva até 30s para baixar a lista do Eureka, e antes disso as chamadas entre eles dão 503.

- Gateway (front-end e Postman): http://localhost:8080
- Painel do Eureka: http://localhost:8761
- Usuários: `admin/admin123` (ADMINISTRADOR), `prof/prof123` (COLABORADOR), `aluno/aluno123` (USUARIO)

**Sem Docker:** suba o `service-discovery`, depois os microserviços e por último o `api-gateway`, cada um com
`./mvnw spring-boot:run`. O banco de cada serviço sobe com o `docker compose up -d` da própria pasta.

**Teste automático:** com tudo no ar e os bancos zerados, rode `./teste-integracao.sh`. São **78 verificações**,
todas pelo Gateway, e todas passaram, sem nenhum serviço simulado.

## O que foi ajustado na junção

| Projeto | Ajuste | Por quê |
|---|---|---|
| ms-ies, ms-centro-academico, ms-curso, ms-disciplina | nenhum | Já seguiam o padrão combinado |
| ms-monitoria | Nome `ms-monitoria` e filtros `?disciplinaId=`, `?discenteId=`, `?docenteId=` | O ms-disciplina chama `http://ms-monitoria?disciplinaId=` |
| ms-relatorio | Nome `ms-relatorio` e chamada a `http://ms-monitoria` | Mesmo padrão de nomes |
| ms-monitoria, ms-relatorio | `mvnw`, `Dockerfile`, `.gitignore` | Rodar igual aos outros |
| ms-docente, ms-discente | **Reescritos** no padrão do ms-curso | Os originais usavam a porta 8080 (a do Gateway), rotas sem `/api`, Spring Boot 4.2 com Spring Cloud SNAPSHOT e Eureka desligado no discente. Também não tinham matrícula, status, `/me` nem os filtros que os outros serviços usam |
| ms-auditoria, ms-relatorio-gerencial | **Criados** | Auditoria e PDFs 5.1, 5.2 e 9.1 do monolito não tinham microserviço |
| api-gateway | Orquestração de monitoria e relatório, auditoria, rotas de histórico e de PDFs | ms-monitoria e ms-relatorio não têm segurança própria, e as regras que cruzam serviços ficam no orquestrador |

O repositório `centrooultimo` é **idêntico ao monolito da 1ª unidade**, que é a base de tudo isto.
