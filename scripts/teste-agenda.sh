#!/usr/bin/env bash
# Teste de ponta a ponta da agenda academica do estudante (RF01 a RF18).
# Uso: ./scripts/teste-agenda.sh   (com o back-end rodando em localhost:8080). Requer curl, jq e GNU date.
# Cria um estudante novo a cada execucao, entao pode rodar varias vezes no mesmo banco.
set -u
API=${API:-http://localhost:8080/api}
KEY=${FRONTEND_KEY:-monitoria-frontend-dev-key}
PASSOU=0; FALHOU=0
export TZ=${AGENDA_FUSO:-America/Bahia}   # o mesmo fuso do back-end (app.agenda.fuso), para "hoje" coincidir
dia() { date -d "$1 days" +%F; }   # dia -3 => tres dias atras
HOJE=$(dia 0)

req() { # metodo url token [json] -> imprime o status HTTP; corpo em /tmp/resp.json
  local m=$1 u=$2 t=$3 d=${4:-}
  local args=(-s -o /tmp/resp.json -w "%{http_code}" -X "$m" "$API$u" -H "X-Frontend-Key: $KEY" -H "Content-Type: application/json")
  [ -n "$t" ] && args+=(-H "Authorization: Bearer $t")
  [ -n "$d" ] && args+=(-d "$d")
  curl "${args[@]}"
}
espera() { # descricao esperado obtido
  if [ "$2" = "$3" ]; then echo "  OK   $1 ($3)"; PASSOU=$((PASSOU+1));
  else echo "  FALHA $1: esperado $2, obtido $3 -> $(head -c 300 /tmp/resp.json)"; FALHOU=$((FALHOU+1)); fi
}
campo() { jq -r "$1" /tmp/resp.json; }

SUF=$(date +%s%N)
EMAIL="estudante.$SUF@exemplo.com"

echo "== RF01 Cadastro e autenticacao por e-mail e senha"
s=$(req POST /auth/cadastro "" "{\"nome\":\"Ana Estudante\",\"email\":\"$EMAIL\",\"senha\":\"segredo123\"}"); espera "cadastro do estudante" 201 "$s"
espera "cadastro ja devolve token" true "$(campo '.token != null')"
espera "perfil ESTUDANTE" true "$(campo '.usuario.perfis | index("ESTUDANTE") != null')"
s=$(req POST /auth/cadastro "" "{\"nome\":\"Outra\",\"email\":\"$EMAIL\",\"senha\":\"segredo123\"}"); espera "e-mail repetido" 422 "$s"
s=$(req POST /auth/cadastro "" '{"nome":"X","email":"nao-e-email","senha":"123"}'); espera "e-mail e senha invalidos" 400 "$s"
UPPER=$(echo "$EMAIL" | tr a-z A-Z)
s=$(req POST /auth/login "" "{\"login\":\"$UPPER\",\"senha\":\"segredo123\"}"); espera "login com e-mail (maiusculas)" 200 "$s"
T=$(campo .token)
s=$(req POST /auth/login "" "{\"login\":\"$EMAIL\",\"senha\":\"errada\"}"); espera "senha errada" 401 "$s"
s=$(req GET /agenda/disciplinas ""); espera "agenda exige login (RNF04)" 401 "$s"
s=$(req POST /auth/cadastro "" "{\"nome\":\"Bruno\",\"email\":\"outro.$SUF@exemplo.com\",\"senha\":\"segredo123\"}"); T2=$(campo .token)

echo "== RF02/RF03/RF04 Disciplinas"
# Aula todos os dias, 19:00-20:40 (100 min = 2 horas-aula de 50 min). CH 20h = 24 h/a; limite = 25% = 6 h/a.
HOR='[{"diaSemana":"MONDAY","horaInicio":"19:00","horaFim":"20:40"},{"diaSemana":"TUESDAY","horaInicio":"19:00","horaFim":"20:40"},{"diaSemana":"WEDNESDAY","horaInicio":"19:00","horaFim":"20:40"},{"diaSemana":"THURSDAY","horaInicio":"19:00","horaFim":"20:40"},{"diaSemana":"FRIDAY","horaInicio":"19:00","horaFim":"20:40"},{"diaSemana":"SATURDAY","horaInicio":"19:00","horaFim":"20:40"},{"diaSemana":"SUNDAY","horaInicio":"19:00","horaFim":"20:40"}]'
DISC="{\"nome\":\"Calculo I\",\"professor\":\"Prof. Silva\",\"cargaHoraria\":20,\"dataInicio\":\"$(dia -6)\",\"dataFim\":\"$(dia 30)\",\"duracaoHoraAula\":50,\"horarios\":$HOR}"
s=$(req POST /agenda/disciplinas "$T" "$DISC"); espera "cadastrar disciplina" 201 "$s"; D1=$(campo .id)
espera "padroes: frequencia 75, notas 0-10, media 6" "75 10 6" "$(campo '"\(.frequenciaMinima) \(.notaMaxima) \(.mediaAprovacao)"')"
s=$(req POST /agenda/disciplinas "$T" "${DISC/\"cargaHoraria\":20/\"cargaHoraria\":0}"); espera "RN01 carga horaria zero" 400 "$s"
s=$(req POST /agenda/disciplinas "$T" "${DISC/\"horaFim\":\"20:40\"/\"horaFim\":\"18:00\"}"); espera "RNF06 horario invalido" 422 "$s"
s=$(req POST /agenda/disciplinas "$T" "{\"nome\":\"Fisica\",\"professor\":\"Prof. Souza\",\"cargaHoraria\":40,\"dataInicio\":\"$(dia -6)\",\"dataFim\":\"$(dia 30)\",\"horarios\":[{\"diaSemana\":\"MONDAY\",\"horaInicio\":\"20:00\",\"horaFim\":\"21:00\"}]}")
espera "conflito de horario com outra disciplina" 422 "$s"
s=$(req POST /agenda/disciplinas "$T" "{\"nome\":\"Fisica\",\"professor\":\"Prof. Souza\",\"cargaHoraria\":40,\"dataInicio\":\"$(dia -6)\",\"dataFim\":\"$(dia 30)\",\"notaMaxima\":100,\"horarios\":[{\"diaSemana\":\"MONDAY\",\"horaInicio\":\"07:00\",\"horaFim\":\"08:40\"}]}")
espera "segunda disciplina (escala 0-100)" 201 "$s"; D2=$(campo .id)
espera "media padrao = 60% da nota maxima" 60 "$(campo '.mediaAprovacao * 1')"
s=$(req PUT /agenda/disciplinas/$D2 "$T" "{\"nome\":\"Fisica I\",\"professor\":\"Prof. Souza\",\"cargaHoraria\":40,\"dataInicio\":\"$(dia -6)\",\"dataFim\":\"$(dia 30)\",\"notaMaxima\":100,\"mediaAprovacao\":70,\"horarios\":[{\"diaSemana\":\"MONDAY\",\"horaInicio\":\"07:00\",\"horaFim\":\"08:40\"}]}")
espera "editar disciplina" "200 Fisica I" "$s $(campo .nome)"
s=$(req GET /agenda/disciplinas "$T"); espera "listar disciplinas" "200 2" "$s $(campo length)"
s=$(req GET /agenda/disciplinas/grade-horaria "$T"); espera "grade horaria semanal" "200 8 MONDAY" "$s $(campo length) $(campo '.[0].diaSemana')"
s=$(req GET /agenda/disciplinas/$D1 "$T2"); espera "outro estudante nao ve a disciplina (RNF04)" 404 "$s"
s=$(req DELETE /agenda/disciplinas/$D1 "$T2"); espera "outro estudante nao exclui a disciplina" 404 "$s"

echo "== RF06 Dias sem aula"
s=$(req POST /agenda/dias-sem-aula "$T" "{\"tipo\":\"FERIADO\",\"descricao\":\"Feriado municipal\",\"dataInicio\":\"$(dia -3)\"}"); espera "cadastrar feriado" 201 "$s"; F1=$(campo .id)
s=$(req POST /agenda/dias-sem-aula "$T" "{\"tipo\":\"RECESSO\",\"descricao\":\"Recesso\",\"dataInicio\":\"$(dia 10)\",\"dataFim\":\"$(dia 5)\"}"); espera "periodo invertido" 422 "$s"
s=$(req PUT /agenda/dias-sem-aula/$F1 "$T" "{\"tipo\":\"FERIADO\",\"descricao\":\"Feriado (editado)\",\"dataInicio\":\"$(dia -3)\"}"); espera "editar feriado" 200 "$s"
s=$(req GET "/agenda/dias-sem-aula?inicio=$(dia -7)&fim=$HOJE" "$T"); espera "consultar dias sem aula" "200 1" "$s $(campo length)"
s=$(req GET /agenda/dias-sem-aula/$F1 "$T2"); espera "outro estudante nao ve o feriado" 404 "$s"

echo "== RF08 Cancelamento e reposicao"
s=$(req POST /agenda/disciplinas/$D1/alteracoes "$T" "{\"tipo\":\"CANCELAMENTO\",\"data\":\"$(dia -2)\",\"motivo\":\"Professor doente\"}"); espera "cancelar aula" 201 "$s"
s=$(req POST /agenda/disciplinas/$D1/alteracoes "$T" "{\"tipo\":\"CANCELAMENTO\",\"data\":\"$(dia -2)\"}"); espera "cancelar de novo" 422 "$s"
s=$(req POST /agenda/disciplinas/$D1/alteracoes "$T" "{\"tipo\":\"REPOSICAO\",\"data\":\"$(dia -1)\",\"horaInicio\":\"08:00\",\"horaFim\":\"09:40\"}"); espera "reposicao" 201 "$s"
s=$(req POST /agenda/disciplinas/$D1/alteracoes "$T" "{\"tipo\":\"REPOSICAO\",\"data\":\"$(dia -1)\",\"horaInicio\":\"19:30\",\"horaFim\":\"20:00\"}"); espera "reposicao em choque com aula" 422 "$s"
s=$(req POST /agenda/disciplinas/$D1/alteracoes "$T" "{\"tipo\":\"REPOSICAO\",\"data\":\"$(dia -3)\",\"horaInicio\":\"08:00\",\"horaFim\":\"09:40\"}"); espera "reposicao em feriado" 422 "$s"
s=$(req GET /agenda/disciplinas/$D1/alteracoes "$T"); espera "listar alteracoes" "200 2" "$s $(campo length)"

echo "== RF09 a RF12 Frequencia"
P() { req PUT /agenda/disciplinas/$D1/presencas "$T" "{\"data\":\"$1\",${3:+\"horaInicio\":\"$3\",}\"presente\":$2}"; }
s=$(P "$(dia -6)" false); espera "falta 1" 200 "$s"
s=$(P "$(dia -5)" false); espera "falta 2" 200 "$s"
s=$(P "$(dia -4)" true); espera "presenca" 200 "$s"; PR=$(campo .id)
s=$(P "$(dia -3)" true); espera "presenca em feriado" 422 "$s"
s=$(P "$(dia -2)" true); espera "presenca em aula cancelada" 422 "$s"
s=$(P "$(dia -1)" true); espera "dia com 2 aulas exige horaInicio" 422 "$s"
s=$(P "$(dia -1)" true 08:00); espera "presenca na reposicao" 200 "$s"
s=$(P "$(dia -1)" true 19:00); espera "presenca na aula regular" 200 "$s"
s=$(P "$(dia 1)" true); espera "aula futura" 422 "$s"
s=$(req GET /agenda/disciplinas/$D1/frequencia "$T"); F=.frequencia
espera "total 24 h/a, limite 6" "24 6" "$(campo "\"\($F.totalUnidades) \($F.limiteFaltas)\"")"
espera "2 faltas = 4 h/a, restam 2" "2 4 2" "$(campo "\"\($F.faltas) \($F.unidadesFalta) \($F.faltasRestantes)\"")"
espera "RN02: cancelada e feriado fora; reposicao conta" "6 5 1" "$(campo "\"\($F.aulasRealizadas) \($F.aulasRegistradas) \($F.aulasSemRegistro)\"")"
espera "percentual (10-4)/10" 60 "$(campo "$F.percentualFrequencia * 1")"
espera "RF12 proximo do limite" PROXIMO_DO_LIMITE "$(campo "$F.situacao")"
s=$(P "$(dia -4)" false); espera "corrigir presenca para falta" 200 "$s"
s=$(req GET /agenda/frequencia "$T"); espera "limite atingido (6 de 6)" LIMITE_ATINGIDO "$(jq -r ".[] | select(.disciplinaId==$D1) | .frequencia.situacao" /tmp/resp.json)"
s=$(req GET "/agenda/disciplinas/$D1/aulas?inicio=$(dia -3)&fim=$(dia -1)" "$T")
espera "aulas com situacao" "SEM_AULA CANCELADA REPOSICAO NORMAL" "$(campo '[.[].situacao] | join(" ")')"
s=$(req DELETE /agenda/presencas/$PR "$T2"); espera "outro estudante nao apaga presenca" 404 "$s"

echo "== RF13 a RF16 Atividades e notas"
A() { req POST /agenda/atividades "$T" "{\"disciplinaId\":$1,\"tipo\":\"$2\",\"titulo\":\"$3\",\"dataEntrega\":\"$4\"${5:+,$5}}"; }
s=$(A $D1 TRABALHO "Lista 1" "$(dia -1)"); espera "trabalho vencido" 201 "$s"; AT1=$(campo .id)
espera "RN07 atrasada" "ATRASADA true" "$(campo '"\(.situacao) \(.atrasada)"')"
s=$(A $D1 PROVA "Prova 1" "$(dia 2)" '"peso":2,"descricao":"Capitulos 1 a 3"'); espera "prova em 2 dias" 201 "$s"; AT2=$(campo .id)
s=$(A $D1 ATIVIDADE "Leitura" "$(dia 20)"); espera "atividade" 201 "$s"; AT3=$(campo .id)
s=$(req POST /agenda/atividades "$T" "{\"disciplinaId\":$D1,\"tipo\":\"PROVA\",\"titulo\":\"Sem data\"}"); espera "RN06 sem data" 400 "$s"
s=$(A $D1 PROVA "Data invalida" "1900-01-01"); espera "RN06 data invalida" 422 "$s"
s=$(A $D1 PROVA "Nota alta" "$(dia 3)" '"nota":11'); espera "RN05 nota acima da escala" 422 "$s"
s=$(req POST /agenda/atividades "$T2" "{\"disciplinaId\":$D1,\"tipo\":\"PROVA\",\"titulo\":\"x\",\"dataEntrega\":\"$HOJE\"}"); espera "atividade em disciplina alheia" 404 "$s"
s=$(req PATCH /agenda/atividades/$AT1/status "$T" '{"status":"CONCLUIDA"}'); espera "RF15 concluir" "200 CONCLUIDA false" "$s $(campo .situacao) $(campo .atrasada)"
s=$(req PATCH /agenda/atividades/$AT1/status "$T" '{"status":"PENDENTE"}'); espera "RF15 voltar para pendente" "200 ATRASADA" "$s $(campo .situacao)"
s=$(req PUT /agenda/atividades/$AT3 "$T" "{\"disciplinaId\":$D1,\"tipo\":\"ATIVIDADE\",\"titulo\":\"Leitura cap. 4\",\"dataEntrega\":\"$(dia 21)\"}"); espera "editar atividade" "200 Leitura cap. 4" "$s $(campo .titulo)"
s=$(req GET "/agenda/atividades?disciplinaId=$D1&status=PENDENTE" "$T"); espera "consultar com filtro" "200 3" "$s $(campo length)"
s=$(req GET "/agenda/atividades?atrasadas=true" "$T"); espera "filtrar atrasadas" "200 1" "$s $(campo length)"
s=$(req PUT /agenda/atividades/$AT2/nota "$T" '{"nota":-1}'); espera "RN05 nota negativa" 422 "$s"
s=$(req PUT /agenda/atividades/$AT1/nota "$T" '{"nota":5}'); espera "RF16 lancar nota" 200 "$s"
s=$(req PUT /agenda/atividades/$AT2/nota "$T" '{"nota":8}'); espera "RF16 lancar nota (peso 2)" 200 "$s"
s=$(req PUT /agenda/atividades/$AT2/nota "$T" '{"nota":8.5}'); espera "RF16 editar nota" "200 8.5" "$s $(campo .nota)"
s=$(req GET /agenda/disciplinas/$D1/notas "$T"); espera "RF17 media ponderada (5*1+8.5*2)/3" "7.33 ACIMA_DA_MEDIA 2" "$(campo '"\(.resultado.media) \(.resultado.situacao) \(.avaliacoes | length)"')"
s=$(req GET /agenda/notas "$T"); espera "RF17 todas as disciplinas" "200 2" "$s $(campo length)"
s=$(req PUT /agenda/disciplinas/$D1 "$T" "${DISC/\"duracaoHoraAula\":50/\"duracaoHoraAula\":50,\"notaMaxima\":5,\"mediaAprovacao\":3}"); espera "RN05 escala menor que notas lancadas" 422 "$s"

echo "== RF18 / RN08 Alertas"
s=$(req GET /agenda/alertas "$T"); espera "alertas" 200 "$s"
espera "tipos de alerta" "ATIVIDADE_ATRASADA LIMITE_DE_FALTAS_ATINGIDO PRAZO_PROXIMO" "$(campo '[.[].tipo] | sort | join(" ")')"
espera "criticos primeiro" CRITICO "$(campo '.[0].nivel')"
P "$(dia -4)" true >/dev/null   # RN08: a correcao reflete imediatamente
req PUT /agenda/atividades/$AT1/nota "$T" '{"nota":5}' >/dev/null
req PATCH /agenda/atividades/$AT1/status "$T" '{"status":"CONCLUIDA"}' >/dev/null
s=$(req GET "/agenda/alertas?diasAntecedencia=1" "$T"); espera "RN08 alertas atualizados" "FREQUENCIA_PROXIMA_DO_LIMITE" "$(campo '[.[].tipo] | join(" ")')"
s=$(req GET "/agenda/alertas" "$T2"); espera "outro estudante sem alertas" "200 0" "$s $(campo length)"

echo "== RF05 / RF07 Calendario"
s=$(req GET "/agenda/calendario?visao=SEMANAL&data=$HOJE" "$T"); espera "semanal = 7 dias, comecando na segunda" "200 7 MONDAY" "$s $(campo '.dias | length') $(campo '.dias[0].diaSemana')"
s=$(req GET "/agenda/calendario?visao=MENSAL&data=$HOJE" "$T"); espera "mensal = dias do mes" "$(date -d "$(date +%Y-%m-01) +1 month -1 day" +%d | sed 's/^0//')" "$(campo '.dias | length')"
s=$(req GET "/agenda/calendario?visao=PERIODO&inicio=$(dia -3)&fim=$(dia 2)" "$T")
espera "feriado no calendario" "Feriado (editado)" "$(campo '.dias[0].semAula[0].descricao')"
espera "aula cancelada no calendario" CANCELADA "$(campo '.dias[1].aulas[0].situacao')"
espera "prova no calendario" "Prova 1" "$(campo '.dias[5].atividades[0].titulo')"
espera "presenca no calendario" "true true" "$(campo '[.dias[2].aulas[].presente] | join(" ")')"
s=$(req GET "/agenda/calendario?visao=PERIODO&inicio=$HOJE&fim=$(dia -1)" "$T"); espera "periodo invertido" 422 "$s"

echo "== Exclusoes"
s=$(req DELETE /agenda/atividades/$AT3 "$T"); espera "excluir atividade" 204 "$s"
s=$(req DELETE /agenda/dias-sem-aula/$F1 "$T"); espera "excluir feriado" 204 "$s"
s=$(req DELETE /agenda/disciplinas/$D2 "$T"); espera "excluir disciplina" 204 "$s"
s=$(req DELETE /agenda/disciplinas/$D1 "$T"); espera "excluir disciplina com registros" 204 "$s"
s=$(req GET /agenda/atividades "$T"); espera "atividades excluidas junto" "200 0" "$s $(campo length)"

echo; echo "Resultado: $PASSOU ok, $FALHOU falha(s)"; [ "$FALHOU" -eq 0 ]
