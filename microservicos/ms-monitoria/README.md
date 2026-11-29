# Microserviço monitoria
Java 17+, Maven, Spring Boot 3.3.5, Eureka e H2 persistente local.

1. Inicie o service-discovery fornecido (Java 21, porta 8761).
2. Execute `mvn spring-boot:run` na pasta deste projeto.
3. Consulte http://localhost:8761 para descobrir a porta aleatória.

API: /api/monitorias (GET, POST, PUT /id, PATCH /id/ativar ou inativar com motivo, GET /id/historico).
Exemplo POST: `{"docenteId":1,"discenteId":1,"disciplinaId":1,"diasSemana":["MONDAY"],"horaInicio":"09:00","horaFim":"09:50","dataInicio":"2026-08-01","dataFim":"2026-12-01"}`. IDs externos informados pelo cliente; não há validação remota de docente/discente/disciplina nem autenticação.

Protótipo acadêmico: não expor publicamente sem autenticação. Compilação e execução não verificadas neste ambiente.

## Erros (padrão do monólito)
Resposta: `{status, erro, mensagem, campos?}`. 400 = validação/JSON inválido, 404 = não encontrado, 409 = restrição do banco, **422 = regra de negócio** (50 min, mesmo semestre, discente único no semestre, monitoria cancelada...).
Lombok fixado em 1.18.42 no pom (necessário para JDK 24+).

## Integração com o API Gateway

- Registrado no Eureka com o nome do `spring.application.name`. O Gateway roteia para ele por `lb://`.
- Este serviço não tem autenticação própria. Quem pode ler e escrever é controlado no API Gateway:
  monitoria é escrita por ADMIN/COLABORADOR, e o relatório é escrito pelo discente (USUARIO).
- Para rodar: `./mvnw spring-boot:run` (Windows: `mvnw.cmd spring-boot:run`).
- `GET /api/monitorias` aceita os filtros opcionais `?disciplinaId=`, `?discenteId=` e `?docenteId=` (o ms-disciplina usa o `disciplinaId` na regra de exclusão).
