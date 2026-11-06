# Back-End: Sistema de Controle de Monitoria de Alunos

API REST em **Java 21 + Spring Boot 3**, com **Spring Security (usuários no banco) + JWT**, **PostgreSQL** e **Flyway**.

## Como rodar

**Opção 1: só com Docker Desktop (não precisa instalar Java nem PostgreSQL)**

```bash
cd backend
docker compose up --build     # sobe o PostgreSQL + a API em http://localhost:8080
```

Para parar, use `Ctrl+C` e depois `docker compose down`. Para apagar o banco e começar do zero, use `docker compose down -v`.

**Opção 2: rodando o Java na máquina (JDK 21)**

```bash
cd backend
docker compose up -d postgres   # só o banco
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run  (o Maven é baixado sozinho)
```

**Testar no VS Code:** instale a extensão **REST Client**, abra `api.http` e clique em *Send Request* em cada requisição, de cima para baixo.

Na primeira execução, o **Flyway** cria todas as tabelas (`src/main/resources/db/migration`) e carrega os dados de teste. O `DataSeeder` cria os usuários:

| Login   | Senha      | Perfil         |
|---------|------------|----------------|
| `admin` | `admin123` | ADMINISTRADOR  |
| `prof`  | `prof123`  | COLABORADOR (docente D0001, CCET) |
| `aluno` | `aluno123` | USUARIO (discente A0001, Eng. de Software) |

Docentes e discentes cadastrados pela API entram com **login = matrícula** e **senha = matrícula** (ou a `senhaInicial` informada no cadastro).

**Swagger (documentação interativa):** http://localhost:8080/swagger-ui.html. Clique em *Authorize* e informe o token JWT e a `X-Frontend-Key`.

**Teste automático de ponta a ponta** (34 verificações, precisa de `curl` e `jq`, banco recém-criado): `./scripts/teste-api.sh`

### Configuração (variáveis de ambiente)

| Variável | Padrão | Para que serve |
|---|---|---|
| `DB_URL` / `DB_USER` / `DB_PASSWORD` | `jdbc:postgresql://localhost:5432/monitoria` / `monitoria` / `monitoria` | Conexão com o banco |
| `FRONTEND_ORIGIN` | `http://localhost:4200` | Única origem aceita pelo CORS |
| `FRONTEND_KEY` | `monitoria-frontend-dev-key` | Chave que o proxy do front envia (vazia = desligado) |
| `JWT_SECRET` | (valor de dev) | Segredo do token. **Troque em produção** (mínimo de 32 caracteres) |
| `ADMIN_LOGIN` / `ADMIN_PASSWORD` | `admin` / `admin123` | Administrador inicial |
| `SEED_DEMO_USERS` | `true` | Cria os usuários `prof` e `aluno` |

## Restrições arquiteturais: como foram atendidas

| Restrição | Implementação |
|---|---|
| 1.2 Java + Spring | Spring Boot 3.3 (Web, Data JPA, Security, Validation) |
| 1.3 Spring Security | `SecurityConfig` + JWT (`JwtService`, `JwtAuthenticationFilter`) + `@PreAuthorize` por perfil |
| 1.3.1 Security com banco | `Usuario implements UserDetails`, carregado pelo `UserDetailsService` via JPA; senhas com BCrypt |
| 1.3.2 Só o front acessa o back | 3 camadas: **(a)** CORS libera apenas `FRONTEND_ORIGIN`; **(b)** `FrontendOnlyFilter` barra com 403 qualquer `/api/**` sem o header `X-Frontend-Key`, que é injetado pelo **proxy** do front, e não pelo navegador; **(c)** em produção, o back não expõe porta e só o container do front o enxerga |
| 1.3.3 / 1.4 PostgreSQL só via back | Apenas o back conhece as credenciais; não exponha a porta 5432 em produção |

## Integração com o front-end (Angular)

1. Copie `docs/proxy.conf.json` para a raiz do projeto Angular e rode `ng serve --proxy-config proxy.conf.json`. O proxy injeta a `X-Frontend-Key` e evita problemas de CORS.
2. No Angular, chame sempre caminhos relativos (`/api/...`).
3. Login: `POST /api/auth/login` com `{"login":"admin","senha":"admin123"}`. Guarde o `token` e envie `Authorization: Bearer <token>` com um `HttpInterceptor`.
4. Use `GET /api/auth/me` para saber os perfis (`ADMINISTRADOR`, `COLABORADOR`, `USUARIO`) e montar o menu. Um usuário pode ter mais de um perfil.
5. PDFs: faça a requisição com `responseType: 'blob'` e abra com `URL.createObjectURL(blob)`.

**Erros** vêm sempre no formato `{status, erro, mensagem, campos?}`:

| Código | Significado |
|---|---|
| `400` | Validação (detalhe por campo em `campos`) |
| `401` | Não logado |
| `403` | Sem permissão |
| `404` | Não encontrado |
| `409` | Violação de restrição do banco |
| `422` | Regra de negócio. Mostre `mensagem` ao usuário |

## Endpoints

Todas as rotas começam com `/api`. "Inativar" e "ativar" recebem `{"motivo": "..."}` (obrigatório) e gravam o histórico.

| Recurso | Rotas | Quem pode |
|---|---|---|
| Auth | `POST /auth/login`, `GET /auth/me`, `PUT /auth/senha` | público / logado |
| IES | `GET/POST /ies`, `GET/PUT/DELETE /ies/{id}`, `PATCH /ies/{id}/inativar\|ativar` | leitura: logado; escrita: ADMIN |
| Centros Acadêmicos | `/centros-academicos` (mesmo padrão; filtro `?iesId=`) | leitura: logado; escrita: ADMIN |
| Cursos | `/cursos` (mesmo padrão; filtro `?centroAcademicoId=`) | leitura: logado; escrita: ADMIN |
| Docentes | `/docentes` (sem DELETE; filtro `?status=ATIVO\|INATIVO`) | ADMIN |
| Discentes | `/discentes` (sem DELETE) | ADMIN, COLABORADOR |
| Disciplinas | `/disciplinas` (colaborador vê/edita só as suas) | ADMIN, COLABORADOR |
| Monitorias | `/monitorias` (sem DELETE) | leitura: cada um vê as suas; escrita: COLABORADOR dono / ADMIN |
| Relatório da monitoria | `/relatorios-monitoria`, `GET /relatorios-monitoria/por-monitoria/{id}` | escrita: discente da monitoria; leitura: discente, docente responsável, ADMIN |
| Usuários e perfis | `GET/POST /usuarios`, `PUT /usuarios/{id}/perfis`, `PATCH /usuarios/{id}/ativar\|inativar` | ADMIN |
| Auditoria | `GET /auditoria?usuario=&page=&size=` | ADMIN |
| Histórico de status | `GET /historico/{ENTIDADE}/{id}` | ADMIN, COLABORADOR |
| PDF 5.1 | `GET /relatorios/estrutura-academica` | ADMIN |
| PDF 5.2 | `GET /relatorios/docentes?status=` | ADMIN |
| PDF 9.1 | `GET /relatorios/minhas-monitorias` | COLABORADOR |
| PDF 11.1 | `GET /relatorios/monitorias/{monitoriaId}/final` | discente, docente responsável, ADMIN |

### Exemplo: cadastrar uma monitoria (colaborador)

```json
POST /api/monitorias
{
  "discenteId": 1,
  "disciplinaId": 1,
  "diasSemana": ["MONDAY", "WEDNESDAY"],
  "horaInicio": "14:00",
  "horaFim": "14:50",
  "dataInicio": "2026-08-03",
  "dataFim": "2026-12-10"
}
```

O docente é preenchido automaticamente pelo usuário logado, e o semestre (`2026.2`) é calculado pela data inicial.

## Regras de negócio implementadas

- **Não excluir com histórico:** IES, CA, Curso e Disciplina só são excluídos se não tiverem vínculos nem histórico; caso contrário, retorna 422 pedindo para inativar. Docente, Discente e Monitoria só podem ser inativados.
- **Inativação com motivo** registrada em `historico_status` (quem, quando, de/para, motivo).
- **Login acompanha o cadastro:** docente ou discente inativo perde o login (exceto se acumular outro perfil, como ADMIN).
- **1 reitor por IES e 1 coordenador por CA:** são campos únicos. Pró-reitorias são uma lista com nomeado e data.
- **Vínculos obrigatórios:**
  - todo CA tem 1 IES
  - todo Curso tem 1 CA
  - todo Docente tem 1 CA
  - todo Discente tem 1 Curso
  - toda Disciplina tem 1 Curso
- **Cadastros inativos não recebem vínculos novos:** não é possível vincular um registro novo a IES, CA ou Curso inativo.
- **Monitoria:**
  - no máximo **50 minutos** por dia
  - data final maior que a inicial, dentro do **mesmo semestre**
  - o discente tem **uma única monitoria ativa por semestre**
  - a disciplina precisa ser do próprio docente
  - discente e disciplina precisam estar ativos
- **Relatório da monitoria:** um por monitoria, e somente o discente da monitoria cadastra ou edita.
- **Auditoria:** toda requisição a `/api/**` (inclusive login e acessos negados) é gravada em `log_auditoria`.

## Agenda acadêmica do estudante (RF01 a RF18)

Módulo separado em `br.ucsal.monitoria.agenda`, que não altera o fluxo de monitoria. O estudante se cadastra sozinho, com e-mail e senha, e organiza as próprias disciplinas, aulas, faltas, provas, trabalhos e notas. **Cada estudante vê somente os próprios dados:** se tentar acessar um registro de outra pessoa, a API responde `404` (RNF04).

```
agenda/
├── entity/      DisciplinaEstudante, HorarioAula, DiaSemAula, AlteracaoCronograma, RegistroPresenca, Atividade
├── regras/      regras de negócio puras, sem Spring e sem banco (Cronograma, CalculadoraFrequencia, CalculadoraNotas, RegrasAlerta)
├── repository/  Spring Data JPA (sempre filtrando pelo usuário dono)
├── dto/ service/ controller/
```

Tabelas criadas na migration `V3__agenda_estudante.sql`.

**Testes (RNF10):**
- `mvn test`: testes unitários das regras, sem precisar de banco.
- `./scripts/teste-agenda.sh`: 86 verificações de ponta a ponta com a API rodando. Pode ser executado várias vezes no mesmo banco.

### Endpoints (todos começam com `/api`)

| Requisito | Rotas |
|---|---|
| RF01 | `POST /auth/cadastro` `{nome, email, senha}` (público; já devolve o token). O login usa `POST /auth/login` com o e-mail no campo `login`. |
| RF02–RF04 | `GET/POST /agenda/disciplinas`, `GET/PUT/DELETE /agenda/disciplinas/{id}`, `GET /agenda/disciplinas/grade-horaria` |
| RF05/RF07 | `GET /agenda/calendario?visao=MENSAL\|SEMANAL&data=AAAA-MM-DD` ou `?visao=PERIODO&inicio=&fim=` |
| RF06 | `GET/POST /agenda/dias-sem-aula` (filtro `?inicio=&fim=`), `GET/PUT/DELETE /agenda/dias-sem-aula/{id}` |
| RF08 | `GET/POST /agenda/disciplinas/{id}/alteracoes`, `DELETE /agenda/alteracoes/{id}` |
| RF09 | `GET /agenda/disciplinas/{id}/aulas?inicio=&fim=`, `PUT /agenda/disciplinas/{id}/presencas` `{data, horaInicio?, presente}`, `DELETE /agenda/presencas/{id}` |
| RF10–RF12 | `GET /agenda/disciplinas/{id}/frequencia`, `GET /agenda/frequencia` |
| RF13–RF15 | `GET/POST /agenda/atividades` (filtros `?disciplinaId=&status=&inicio=&fim=&atrasadas=`), `GET/PUT/DELETE /agenda/atividades/{id}`, `PATCH /agenda/atividades/{id}/status` |
| RF16/RF17 | `PUT /agenda/atividades/{id}/nota` `{nota}` (`null` apaga a nota), `GET /agenda/disciplinas/{id}/notas`, `GET /agenda/notas` |
| RF18 | `GET /agenda/alertas?diasAntecedencia=3` |

Exemplo de cadastro de disciplina. Os campos marcados como opcionais assumem estes valores padrão: frequência mínima de 75%, contagem por hora-aula de 60 minutos, notas de 0 a 10 e média 6.

```json
POST /api/agenda/disciplinas
{
  "nome": "Cálculo I", "professor": "Prof. Silva", "cargaHoraria": 60,
  "dataInicio": "2026-08-03", "dataFim": "2026-12-12",
  "frequenciaMinima": 75, "contagemFrequencia": "POR_HORA_AULA", "duracaoHoraAula": 50,
  "notaMaxima": 10, "mediaAprovacao": 6,
  "horarios": [{"diaSemana": "MONDAY", "horaInicio": "19:00", "horaFim": "20:40"}]
}
```

### Como as regras foram interpretadas

- **Cronograma:** é calculado a partir do horário semanal e do período da disciplina (`dataInicio`/`dataFim`). Feriados, recessos e dias sem aula valem para todas as disciplinas do estudante.
- **Cancelamento e reposição:**
  - No cancelamento, informe a data de uma aula prevista. Se não informar `horaInicio`, todas as aulas da disciplina naquele dia são canceladas. A presença que já estava registrada nessa aula é removida.
  - A reposição é uma aula extra. Ela não pode cair em dia sem aula nem coincidir com outra aula da mesma disciplina.
- **Presença:** só pode ser registrada em aula que já aconteceu e que conta para a frequência. Se houver duas aulas no mesmo dia, é preciso informar `horaInicio`.
- **RN02 (percentual de frequência):** é calculado sobre as aulas realizadas que têm registro de presença ou falta. Aulas canceladas, dias sem aula e aulas futuras ficam de fora. A resposta também informa `aulasSemRegistro`.
- **RN03/RN04 (limite de faltas):** `floor(total × (100 − frequência mínima) / 100)`.
  - Em `POR_HORA_AULA`, o total é `carga horária × 60 / duração da hora-aula`. Cada aula vale `round(duração da aula / duração da hora-aula)` horas-aula. Exemplo: uma aula de 19:00 a 20:40, com hora-aula de 50 minutos, vale 2.
  - Em `POR_AULA`, cada aula vale 1, e o total é a carga horária dividida pela duração média das aulas.
- **RF12 (situação da frequência):**
  - `PROXIMO_DO_LIMITE`: restam no máximo 25% do limite (no mínimo 1).
  - `LIMITE_ATINGIDO`: as faltas chegaram exatamente ao limite.
  - `LIMITE_EXCEDIDO`: as faltas passaram do limite.
- **RN05 (notas):** a nota vai de 0 até a `notaMaxima` da disciplina, com no máximo 2 casas decimais. A escala não pode ser reduzida para abaixo de notas já lançadas.
  - A média é ponderada pelo `peso` das avaliações que já têm nota.
  - A resposta também informa a média necessária nas avaliações que ainda não têm nota.
  - Entram na média as provas, avaliações e trabalhos, além de qualquer atividade que tenha nota.
- **RN06/RN07 (atividades):** a data de realização ou entrega é obrigatória e deve estar entre 2000 e 2100. A atividade fica `ATRASADA` quando a data passou e o status continua `PENDENTE`.
- **RN08 (alertas):** não são gravados no banco. São calculados a cada consulta, então qualquer mudança em presenças, prazos ou status aparece na hora. O alerta de frequência só aparece para disciplinas em andamento.
- **Validações extras (RNF06):** a API recusa horários com término antes do início, horários sobrepostos na mesma disciplina, choque de horário com outra disciplina do mesmo período e média de aprovação maior que a nota máxima.
- **"Hoje":** usa o fuso `app.agenda.fuso`, que por padrão é `America/Bahia`.

## Estrutura do código

```
src/main/java/br/ucsal/monitoria
├── config/      SecurityConfig, CORS, Swagger, DataSeeder
├── security/    JWT, filtro de front-end, UsuarioLogado
├── audit/       interceptor de auditoria
├── entity/      entidades JPA
├── repository/  Spring Data JPA
├── dto/         records de entrada (Request) e saída (Response)
├── service/     regras de negócio
├── report/      geração de PDF (OpenPDF)
├── controller/  endpoints REST
└── exception/   erros padronizados
```

Para criar um cadastro novo, siga o fluxo **Entity → Repository → Dto → Service → Controller** (use `Ies*` como modelo) e crie uma migration `V3__...sql` para a tabela. Nunca edite uma migration que já rodou.

## Pontos a confirmar com o professor

O cenário pede para levantar ambiguidades. Estas são as decisões tomadas:

1. **"Discente único no semestre":** foi implementado como uma monitoria ativa por discente por semestre.
2. **Reitor, pró-reitores e coordenadores:** foram guardados como nomes, e não como usuários do sistema.
3. **Login do discente:** é criado automaticamente quando o colaborador o cadastra (login e senha = matrícula).
4. **"Frequência dos alunos":** é uma lista de (data, aluno, matrícula, presente).
5. **Semestres:** uma monitoria não atravessa semestres (jan–jun = `.1`, jul–dez = `.2`).
