# Passo a passo do sistema completo (bem simples)

O sistema está **completo**: são **13 projetos**, juntando o seu trabalho e o dos colegas. Rodei o teste
automático com tudo ligado, sem nenhum serviço simulado, e passaram **78 de 78 verificações**.

## Os arquivos

| Arquivo | Para que serve |
|---|---|
| `sistema-completo.zip` | **Tudo junto numa pasta só.** Use para rodar e para a apresentação |
| `monitoria-<nome>.zip` (13 arquivos) | Um projeto por arquivo, para subir **cada um no seu repositório** (regra 3 do TED) |
| `FORMULARIO-ENTREGA.md` | Texto pronto (Objetivo, Funcionalidades e Link) de cada projeto para colar no formulário |
| `LEIA-ME-PASSO-A-PASSO.md` | Este guia |

## De quem é cada projeto

| Projeto | Quem fez |
|---|---|
| service-discovery, api-gateway, ms-autenticacao | **você** |
| ms-auditoria, ms-relatorio-gerencial | **criados agora** (eram partes do monolito sem microserviço). Podem ficar com você ou com quem tiver menos de 2 microserviços (regra 5) |
| ms-ies, ms-centro-academico, ms-curso, ms-disciplina | colegas, sem alteração |
| ms-monitoria, ms-relatorio | colegas, com ajustes pequenos (nome no Eureka e um filtro) |
| ms-docente, ms-discente | colegas, **reescritos** (o original não funcionava com o resto) |

⚠️ **Avise os colegas.** Cada aluno apresenta o próprio microserviço (regra 7):
- os do **docente** e do **discente** precisam **ler o código novo** antes da apresentação;
- os de **monitoria** e **relatório** precisam saber dos ajustes.

O README de cada projeto explica tudo.

---

## 1. Subir no GitHub (um repositório por projeto)

Para cada `monitoria-<nome>.zip`:
1. No GitHub, clique em **New repository**, use o nome do zip (ex.: `monitoria-api-gateway`) e marque **Private**.
2. Clique em **uploading an existing file**, descompacte o zip e **arraste o conteúdo da pasta**. Clique em **Commit changes**.
3. Vá em **Settings → Collaborators → Add people** e adicione **fcatv**.

Depois, cole os links no formulário usando o `FORMULARIO-ENTREGA.md`.

---

## 2. Rodar tudo (para a apresentação)

Precisa do **Docker Desktop** instalado e aberto.
1. Descompacte o `sistema-completo.zip`.
2. Abra um terminal dentro da pasta.
3. Rode:

```bash
docker compose up --build
```

- A primeira vez demora alguns minutos, porque baixa e compila tudo.
- **Quando terminar de subir, espere mais 1 minuto**: os serviços levam um tempo para se encontrarem no Eureka.
- Abra **http://localhost:8761**: devem aparecer 12 serviços. É bom mostrar isso na apresentação.
- O front-end e o Postman usam **http://localhost:8080** (o Gateway), igual na 1ª unidade.

Usuários prontos: `admin/admin123`, `prof/prof123`, `aluno/aluno123`.

---

## 3. Testar

- **VS Code:** abra `api-gateway/teste-gateway.http` com a extensão **REST Client** e clique em **Send Request**.
- **Postman:** sempre com o header `X-Frontend-Key: monitoria-frontend-dev-key` e o token em `Authorization: Bearer ...`.
- **Teste automático** (Git Bash no Windows, ou terminal no Mac/Linux), com tudo rodando e os bancos zerados:

```bash
./teste-integracao.sh
```

Ele testa 78 coisas:
- login e permissões;
- IES, CA e cursos;
- docentes e discentes, com a criação do login;
- disciplinas;
- monitorias com todas as regras;
- relatório;
- os 4 PDFs;
- histórico;
- exclusões;
- auditoria.

Para zerar os bancos e rodar de novo:

```bash
docker compose down -v
```

---

## 4. O que falar na apresentação (a sua parte)

- **Eureka:** "Todos os 12 serviços se registram aqui, e cada um acha o outro pelo nome." Mostre o painel em `:8761`.
- **Gateway / orquestrador:** "É a única entrada. Confere o login e o perfil e manda para o serviço certo. Quando uma
  ação envolve vários serviços, ele coordena. Por exemplo: ao cadastrar uma monitoria, ele confere no ms-disciplina se
  a disciplina é do professor, no ms-discente se o aluno está ativo, e só então grava no ms-monitoria. Ao cadastrar um
  docente, cria o cadastro e o login. Se o login falhar, desfaz o cadastro."
- **ms-autenticacao:** "Cuida só do login e dos usuários, com banco próprio."
- **ms-auditoria:** "O Gateway registra aqui tudo o que acontece no sistema."
- **ms-relatorio-gerencial:** "Monta os PDFs juntando dados de vários serviços, sem banco próprio."
