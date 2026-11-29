# Microserviço relatorio
Java 17+, Maven, Spring Boot 3.3.5, Eureka e H2 persistente local.

1. Inicie o service-discovery fornecido (Java 21, porta 8761).
2. Execute `mvn spring-boot:run` na pasta deste projeto.
3. Consulte http://localhost:8761 para descobrir a porta aleatória.

API: /api/relatorios-monitoria (GET, POST, PUT /id, PATCH /id/ativar ou inativar com motivo, GET /id/historico).
Inicie monitoria antes de cadastrar relatórios. Exemplo POST: `{"monitoriaId":1,"tipo":"PRESENCIAL","localAtuacao":"Sala 1","frequencia":[{"data":"2026-08-03","alunoNome":"Aluno","presente":true}]}`. PDF: GET /relatorios/monitorias/1/final. Consulta monitoria via Eureka. Não inclui relatórios administrativos nem autenticação.

Protótipo acadêmico: não expor publicamente sem autenticação. Compilação e execução não verificadas neste ambiente.

## Erros (padrão do monólito)
Resposta: `{status, erro, mensagem, campos?}`. 400 = validação/JSON inválido, 404 = não encontrado, 409 = restrição do banco, **422 = regra de negócio** (monitoria inexistente/cancelada, relatório duplicado...), 503 = serviço monitoria indisponível.
PDF (`GET /relatorios/monitorias/{id}/final`): inclui dados da monitoria (semestre, período, dias, horário, IDs de docente/discente/disciplina) consultados no serviço monitoria; se ele estiver fora do ar, o PDF sai sem esse bloco. Lombok fixado em 1.18.42 no pom (necessário para JDK 24+).

## Integração com o API Gateway

- Registrado no Eureka com o nome do `spring.application.name`. O Gateway roteia para ele por `lb://`.
- Este serviço não tem autenticação própria. Quem pode ler e escrever é controlado no API Gateway:
  monitoria é escrita por ADMIN/COLABORADOR, e o relatório é escrito pelo discente (USUARIO).
- Para rodar: `./mvnw spring-boot:run` (Windows: `mvnw.cmd spring-boot:run`).
