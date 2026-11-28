# Texto para o formulário de entrega

Um bloco por repositório. Copie e cole, trocando `SEU-USUARIO` pelo usuário do GitHub de quem fez cada projeto.
Pela regra 7, cada microserviço fica no repositório do aluno que o construiu.

---

## API Gateway

**Objetivo:** Ser a única porta de entrada do sistema. O front-end da 1ª unidade aponta para o Gateway na mesma
porta 8080. Ele encaminha cada requisição ao microserviço responsável, localizado pelo Eureka, e acumula o papel de
**orquestrador** nas funcionalidades que envolvem mais de um microserviço.

**Funcionalidades:**
- Roteamento dinâmico pelo Eureka (`lb://nome-do-servico`), com balanceamento de carga.
- Validação do token JWT e regras de acesso por perfil (ADMINISTRADOR, COLABORADOR, USUARIO), centralizadas.
- Repasse do usuário logado aos microserviços (headers `X-Usuario-*`, `X-Docente-Id`, `X-Discente-Id`).
- Orquestração do cadastro de docente/discente: cria o cadastro e depois o login no ms-autenticacao, com
  compensação se o login falhar. Ao ativar/inativar, sincroniza o login.
- Orquestração da monitoria: o docente é preenchido com o usuário logado, e a disciplina (do docente e ativa) e o
  discente (ativo) são conferidos no ms-disciplina e no ms-discente. Cada um vê só as suas monitorias.
- Orquestração do relatório da monitoria: só o discente monitor cadastra e edita, conferido no ms-monitoria.
- Auditoria: toda requisição é enviada ao ms-auditoria.
- Rota única de histórico `/api/historico/{ENTIDADE}/{id}`, redirecionada ao dono do cadastro.
- CORS só para o front, `X-Frontend-Key`, erros padronizados e 503 quando um serviço está fora do ar.

**Link do Repositório:** https://github.com/SEU-USUARIO/monitoria-api-gateway

---

## Service Discovery (Eureka)

**Objetivo:** Ser o catálogo central de serviços. O Gateway e todos os microserviços se registram nele pelo nome,
e assim um serviço localiza outro sem IP ou porta fixos.

**Funcionalidades:**
- Servidor Eureka (`@EnableEurekaServer`) na porta 8761.
- Registro de todos os recursos: Gateway e 11 microserviços.
- Heartbeat: instâncias que param de responder saem do registro.
- Consulta por nome, usada no roteamento `lb://` e nas chamadas entre serviços.
- Painel web com os serviços ativos.

**Link do Repositório:** https://github.com/SEU-USUARIO/monitoria-service-discovery

---

## ms-autenticacao (segurança)

**Objetivo:** Cuidar da identidade e do acesso: login com JWT e gestão de usuários e perfis, com banco próprio.

**Funcionalidades:**
- Login (`POST /api/auth/login`) com senha BCrypt, devolvendo o token JWT.
- Dados do usuário logado (`/api/auth/me`) e troca de senha.
- Usuários e perfis: listar, criar, alterar perfis, ativar e inativar (ADMIN).
- API interna para o orquestrador criar o login de docente/discente e sincronizar o status.

**Link do Repositório:** https://github.com/SEU-USUARIO/monitoria-ms-autenticacao

---

## ms-auditoria

**Objetivo:** Registrar e consultar o log de todas as requisições feitas ao sistema (requisito 4 do monolito).

**Funcionalidades:**
- Recebe do Gateway um registro por requisição: usuário, método, caminho, serviço, status e IP.
- Consulta paginada com filtro por usuário (`GET /api/auditoria`), somente para ADMIN.

**Link do Repositório:** https://github.com/SEU-USUARIO/monitoria-ms-auditoria

---

## ms-relatorio-gerencial

**Objetivo:** Gerar os relatórios gerenciais em PDF juntando dados de vários microserviços (requisitos 5.1, 5.2 e 9.1).

**Funcionalidades:**
- 5.1: estrutura acadêmica (IES, CAs e cursos), com dados do ms-ies, ms-centro-academico e ms-curso.
- 5.2: docentes ativos e inativos, com dados do ms-docente e ms-centro-academico.
- 9.1: monitorias e relatórios do colaborador, com dados do ms-monitoria, ms-discente, ms-disciplina e ms-relatorio.
- Identificação de quem emitiu e da data e hora.

**Link do Repositório:** https://github.com/SEU-USUARIO/monitoria-ms-relatorio-gerencial

---

## ms-ies

**Objetivo:** Gerenciar as Instituições de Ensino Superior, topo da estrutura acadêmica.

**Funcionalidades:** cadastrar, listar, consultar e alterar IES, com reitor e pró-reitorias; inativar e ativar com
motivo e histórico; excluir só sem vínculos, consultando o ms-centro-academico.

**Link do Repositório:** https://github.com/SEU-USUARIO/monitoria-ms-ies

---

## ms-centro-academico

**Objetivo:** Gerenciar os Centros Acadêmicos, ligados a uma IES ativa (consultada no ms-ies).

**Funcionalidades:** cadastrar, listar (filtro por IES), consultar e alterar; inativar e ativar com motivo e
histórico; excluir só sem cursos e docentes, consultando o ms-curso e o ms-docente.

**Link do Repositório:** https://github.com/SEU-USUARIO/monitoria-ms-centro-academico

---

## ms-curso

**Objetivo:** Gerenciar os Cursos, ligados a um Centro Acadêmico ativo (consultado no ms-centro-academico).

**Funcionalidades:** cadastrar, listar (filtros por CA e status), consultar e alterar, com coordenador e turnos;
inativar e ativar com histórico; excluir só sem disciplinas e discentes.

**Link do Repositório:** https://github.com/SEU-USUARIO/monitoria-ms-curso

---

## ms-docente

**Objetivo:** Gerenciar o cadastro de docentes, ligados a um Centro Acadêmico ativo.

**Funcionalidades:** cadastrar (o login é criado pelo orquestrador), listar (filtros por status e CA), consultar e
alterar; inativar e ativar com histórico (o login acompanha); `GET /api/docentes/me` com o docente logado.

**Link do Repositório:** https://github.com/SEU-USUARIO/monitoria-ms-docente

---

## ms-discente

**Objetivo:** Gerenciar o cadastro de discentes (alunos), ligados a um curso ativo (consultado no ms-curso).

**Funcionalidades:** cadastrar (login = matrícula, criado pelo orquestrador), listar (filtros por curso e status),
consultar e alterar; inativar e ativar com histórico; `GET /api/discentes/me`.

**Link do Repositório:** https://github.com/SEU-USUARIO/monitoria-ms-discente

---

## ms-disciplina

**Objetivo:** Gerenciar as disciplinas que cada docente leciona, ligadas a um curso ativo.

**Funcionalidades:** cadastrar (o docente é o usuário logado, consultado no ms-docente); o docente vê e altera só as
suas; inativar e ativar com histórico; excluir só sem monitorias (consulta o ms-monitoria).

**Link do Repositório:** https://github.com/SEU-USUARIO/monitoria-ms-disciplina

---

## ms-monitoria

**Objetivo:** Gerenciar as monitorias (docente, discente monitor, disciplina, dias e horários).

**Funcionalidades:** cadastrar e alterar com as regras do monolito: no máximo 50 minutos por dia, início e fim no
mesmo semestre e uma monitoria ativa por discente no semestre; listar com filtros; inativar e ativar com histórico;
situação (em curso, finalizada, cancelada).

**Link do Repositório:** https://github.com/SEU-USUARIO/monitoria-ms-monitoria

---

## ms-relatorio

**Objetivo:** Gerenciar o relatório de cada monitoria (tipo, local, ocorrências, frequência e considerações) e gerar
o PDF final.

**Funcionalidades:** um relatório por monitoria ativa (conferida no ms-monitoria); alterar, inativar e ativar com
histórico; PDF 11.1 do relatório final.

**Link do Repositório:** https://github.com/SEU-USUARIO/monitoria-ms-relatorio
