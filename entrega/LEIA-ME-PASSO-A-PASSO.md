# Passo a passo do sistema completo (bem simples)

Juntei o seu trabalho com o dos colegas. Agora são **10 projetos**, e cada um tem o seu `.zip`.

| Arquivo | O que é | De quem |
|---|---|---|
| `monitoria-service-discovery.zip` | **Eureka**: a "lista telefônica" onde todo serviço se cadastra | você |
| `monitoria-api-gateway.zip` | **Gateway**: a "portaria", a única entrada do sistema | você |
| `monitoria-ms-autenticacao.zip` | Login, senha, usuários e perfis | você |
| `monitoria-ms-ies.zip` | Cadastro de IES (instituições) | colega |
| `monitoria-ms-docente.zip` | Cadastro de docentes | colega (reescrito, veja abaixo) |
| `monitoria-ms-discente.zip` | Cadastro de discentes | colega (reescrito, veja abaixo) |
| `monitoria-ms-curso.zip` | Cadastro de cursos | colega |
| `monitoria-ms-disciplina.zip` | Cadastro de disciplinas | colega |
| `monitoria-ms-monitoria.zip` | Cadastro de monitorias | colega (pequeno ajuste) |
| `monitoria-ms-relatorio.zip` | Relatório da monitoria e PDF | colega (pequeno ajuste) |
| `sistema-completo.zip` | Tudo junto numa pasta só, para rodar | n/a |

**Ainda faltam:** `ms-centro-academico` e `ms-auditoria`. O **ms-ies**, o **ms-curso** e o **ms-docente** dependem do
**ms-centro-academico**: sem ele, cadastrar curso ou docente dá erro 503. Quando chegar, me envie que eu encaixo.

---

## ⚠️ Avise os colegas do docente e do discente

O código que eles mandaram **não funcionava junto com o resto**:
- rodava na porta 8080 (a mesma do Gateway);
- as rotas não tinham `/api`;
- o discente estava desligado do Eureka e era uma cópia do docente;
- faltavam matrícula, status, ativar/inativar e segurança.

Eu reescrevi os dois no mesmo padrão do ms-curso. Como **cada aluno apresenta o próprio microserviço**, eles precisam
**ler e entender** o código novo antes da apresentação. O README de cada um explica tudo.

Os colegas de monitoria e relatório só precisam saber de dois ajustes pequenos:
- o nome no Eureka virou `ms-monitoria` e `ms-relatorio`;
- a monitoria ganhou o filtro `?disciplinaId=`.

---

## 1. Criar os repositórios no GitHub

Pelo PDF, **cada projeto vai em um repositório separado**. Cada aluno sobe os seus.

Para cada `.zip`:
1. No GitHub, clique em **New repository**, digite o nome (ex.: `monitoria-api-gateway`) e marque **Private**.
2. Clique em **uploading an existing file**.
3. Descompacte o `.zip` e **arraste o conteúdo da pasta** para a página. Clique em **Commit changes**.
4. Vá em **Settings → Collaborators → Add people** e adicione **fcatv**.

Os seus 3 links (Eureka, Gateway e ms-autenticacao) vão no formulário.

---

## 2. Rodar o sistema inteiro

O mais fácil é usar o **Docker Desktop**:
1. Descompacte o `sistema-completo.zip`.
2. Abra um terminal dentro da pasta.
3. Rode:

```bash
docker compose up --build
```

A primeira vez demora alguns minutos. **Depois que tudo subir, espere mais 1 minuto**: cada serviço leva até 30
segundos para "achar" os outros no Eureka, e antes disso pode aparecer o erro 503 ("serviço indisponível"). Depois:
- **http://localhost:8761**: painel do Eureka. Devem aparecer todos os serviços.
- **http://localhost:8080**: o Gateway. É para onde o front-end e o Postman apontam.

Usuários prontos: `admin/admin123`, `prof/prof123`, `aluno/aluno123`.

---

## 3. Testar

**Pelo VS Code:** abra o `api-gateway/teste-gateway.http` com a extensão **REST Client** e clique em **Send Request**.

**Teste automático** (Linux, Mac ou Git Bash no Windows), com tudo rodando:

```bash
./teste-integracao.sh
```

São 41 verificações, e no meu teste deram **41 OK**. Ele testa:
- login e permissões;
- IES;
- cursos e disciplinas;
- docentes e discentes, com a criação do login;
- monitorias, incluindo a regra dos 50 minutos;
- relatório e PDF;
- as regras de exclusão.

---

## 4. O que falar na apresentação (a sua parte)

- **Eureka:** "Todos os serviços se registram aqui. O Gateway acha cada serviço pelo nome, sem IP fixo." Mostre o painel em `:8761`.
- **Gateway:** "É a única entrada. Confere o login e o perfil e manda cada pedido para o microserviço certo. Também é o
  **orquestrador**: ao cadastrar um docente, chama o ms-docente e depois o ms-autenticacao para criar o login. Se o login
  falhar, desfaz o cadastro. Ao inativar o docente, bloqueia o login dele."
- **ms-autenticacao:** "Cuida só de login e usuários, com banco próprio. Tem controller, dto, model, repository e service."
