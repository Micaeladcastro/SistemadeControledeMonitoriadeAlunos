# ms-relatorio-gerencial: Relatórios Gerenciais em PDF

Parte do **Sistema de Controle de Monitoria de Alunos** (TED 2ª unidade). É um microserviço extra (regra 8 do TED),
extraído dos requisitos 5.1, 5.2 e 9.1 do monolito. O PDF 11.1 (relatório final da monitoria) fica no **ms-relatorio**.

**Objetivo:** gerar os relatórios gerenciais em PDF. Ele **não tem banco**: monta cada PDF consultando os
microserviços donos dos dados, localizados pelo Eureka e com o token do usuário repassado. Assim cada serviço
continua aplicando as próprias regras de acesso.

| | |
|---|---|
| Nome no Eureka | `ms-relatorio-gerencial` |
| Porta padrão | `8089` |
| Banco | não tem |

## Endpoints (mesmas rotas do monolito)

| Método | Rota | Quem pode | Conteúdo | Dados vêm de |
|---|---|---|---|---|
| GET | `/api/relatorios/estrutura-academica` | ADMINISTRADOR | 5.1: IES, pró-reitorias, centros acadêmicos e cursos com os vínculos | ms-ies, ms-centro-academico, ms-curso |
| GET | `/api/relatorios/docentes?status=` | ADMINISTRADOR | 5.2: docentes ativos e inativos, com CA e IES | ms-docente, ms-centro-academico |
| GET | `/api/relatorios/minhas-monitorias` | COLABORADOR | 9.1: monitorias ativas, finalizadas por semestre e canceladas, e os relatórios | ms-docente, ms-monitoria, ms-discente, ms-disciplina, ms-relatorio |

O PDF informa **quem emitiu** (nome e login, vindos do token pelos headers `X-Usuario-*` do Gateway) e a data e hora.

## Estrutura

```
controller/  RelatorioGerencialController
service/     RelatorioGerencialService (busca e junta os dados)
client/      ServicosClient (chamadas aos outros microserviços via Eureka)
report/      PdfBuilder (o mesmo do monolito, com OpenPDF)
security/    validação do JWT       config/  SecurityConfig, RestClient @LoadBalanced
```

## Como rodar

```bash
./mvnw spring-boot:run      # precisa do Eureka e dos serviços acima no ar
```
