#!/bin/bash
# Teste de ponta a ponta do sistema inteiro, sempre pelo API Gateway (precisa de curl e python3).
# Rode com todos os servicos no ar e bancos recem-criados:  ./teste-integracao.sh
# IMPORTANTE: espere ~1 minuto depois de subir tudo. Cada servico demora ate 30s para baixar a lista do
# Eureka; antes disso as chamadas entre servicos respondem 503 ("servico indisponivel").
G=${GATEWAY:-http://localhost:8080}
K="X-Frontend-Key: ${FRONTEND_KEY:-monitoria-frontend-dev-key}"
J="Content-Type: application/json"
OK=0; FALHA=0; R=$(mktemp)

tok() { curl -s -X POST $G/api/auth/login -H "$J" -H "$K" -d "{\"login\":\"$1\",\"senha\":\"$2\"}" \
        | python3 -c "import json,sys;print(json.load(sys.stdin).get('token',''))" 2>/dev/null; }
# uso: verifica "descricao" codigo_esperado token metodo caminho [corpo]
verifica() {
  local desc=$1 esperado=$2 token=$3 metodo=$4 caminho=$5 corpo=$6
  local args=(-s -o "$R" -w "%{http_code}" -X "$metodo" "$G$caminho" -H "$K" -H "$J")
  [ -n "$token" ] && args+=(-H "Authorization: Bearer $token")
  [ -n "$corpo" ] && args+=(-d "$corpo")
  local codigo; codigo=$(curl "${args[@]}")
  if [ "$codigo" = "$esperado" ]; then OK=$((OK+1)); echo "  OK    [$codigo] $desc"
  else FALHA=$((FALHA+1)); echo "  FALHA [$codigo, esperado $esperado] $desc"; head -c 300 "$R"; echo; fi
}
# confere um campo/tamanho da ultima resposta: confere "descricao" "expressao python sobre d" "valor esperado"
confere() {
  local valor; valor=$(python3 -c "import json,sys; d=json.load(open('$R')); print($2)" 2>/dev/null)
  if [ "$valor" = "$3" ]; then OK=$((OK+1)); echo "  OK    $1 = $valor"
  else FALHA=$((FALHA+1)); echo "  FALHA $1 = '$valor' (esperado '$3')"; fi
}

TA=$(tok admin admin123); TP=$(tok prof prof123); TU=$(tok aluno aluno123)
MON='"diasSemana":["MONDAY","WEDNESDAY"],"horaInicio":"14:00","horaFim":"14:50","dataInicio":"2026-08-03","dataFim":"2026-12-10"'

echo "== Autenticacao (ms-autenticacao)"
verifica "login com senha errada" 401 "" POST /api/auth/login '{"login":"admin","senha":"x"}'
verifica "dados do usuario logado" 200 "$TP" GET /api/auth/me
verifica "sem token" 401 "" GET /api/cursos
verifica "professor nao lista usuarios" 403 "$TP" GET /api/usuarios

echo "== Estrutura academica (ms-ies, ms-centro-academico, ms-curso)"
verifica "aluno lista IES" 200 "$TU" GET /api/ies
verifica "professor nao cadastra IES" 403 "$TP" POST /api/ies '{}'
verifica "admin cadastra IES" 201 "$TA" POST /api/ies '{"sigla":"UNEB","nome":"Universidade do Estado da Bahia","email":"contato@uneb.br","telefone":"71 3117","reitor":"Reitor UNEB","proReitorias":[{"nome":"Pro-Reitoria de Graduacao","nomeado":"Fulano"}]}'
verifica "IES com sigla repetida" 422 "$TA" POST /api/ies '{"sigla":"UNEB","nome":"Outra","email":"o@uneb.br","telefone":"71","reitor":"X"}'
verifica "aluno lista centros academicos" 200 "$TU" GET /api/centros-academicos
confere "siglas dos CAs" "','.join(sorted(c['sigla'] for c in d))" "CCET,CTC"
verifica "admin cadastra CA na UNEB (ms-centro-academico -> ms-ies)" 201 "$TA" POST /api/centros-academicos '{"sigla":"DCET","nome":"Departamento de Ciencias Exatas","email":"dcet@uneb.br","telefone":"71 3117","coordenador":"Coord DCET","iesId":3}'
verifica "CA em IES inexistente" 404 "$TA" POST /api/centros-academicos '{"sigla":"X","nome":"X","email":"x@x.br","telefone":"71","coordenador":"X","iesId":999}'
verifica "aluno lista cursos" 200 "$TU" GET /api/cursos
verifica "professor nao cadastra curso" 403 "$TP" POST /api/cursos '{}'
verifica "admin cadastra curso (ms-curso -> ms-centro-academico)" 201 "$TA" POST /api/cursos '{"sigla":"SI","descricao":"Sistemas de Informacao","centroAcademicoId":1,"turnos":["NOTURNO"],"coordenador":"Coord SI"}'

echo "== Docentes (ms-docente + orquestracao com ms-autenticacao)"
verifica "admin lista docentes" 200 "$TA" GET /api/docentes
verifica "professor ve o proprio cadastro (/me)" 200 "$TP" GET /api/docentes/me
verifica "professor nao lista docentes" 403 "$TP" GET /api/docentes
verifica "admin cadastra docente (cria login)" 201 "$TA" POST /api/docentes '{"matricula":"D0002","nome":"Maria Docente","email":"maria@ucsal.br","telefone":"71 9999","centroAcademicoId":1,"senhaInicial":"maria123"}'
verifica "matricula repetida" 422 "$TA" POST /api/docentes '{"matricula":"D0002","nome":"Outra","email":"o@ucsal.br","telefone":"71","centroAcademicoId":1}'
verifica "docente em CA inexistente" 404 "$TA" POST /api/docentes '{"matricula":"D0009","nome":"X","email":"x@ucsal.br","telefone":"71","centroAcademicoId":999}'
verifica "novo docente faz login" 200 "" POST /api/auth/login '{"login":"D0002","senha":"maria123"}'
verifica "inativar docente" 200 "$TA" PATCH /api/docentes/2/inativar '{"motivo":"Saiu da instituicao"}'
verifica "docente inativo nao faz login" 401 "" POST /api/auth/login '{"login":"D0002","senha":"maria123"}'
verifica "reativar docente" 200 "$TA" PATCH /api/docentes/2/ativar '{"motivo":"Voltou"}'
verifica "docente reativado faz login" 200 "" POST /api/auth/login '{"login":"D0002","senha":"maria123"}'
TM=$(tok D0002 maria123)

echo "== Discentes (ms-discente + orquestracao com ms-autenticacao)"
verifica "professor lista discentes" 200 "$TP" GET /api/discentes
verifica "aluno ve o proprio cadastro (/me)" 200 "$TU" GET /api/discentes/me
verifica "aluno nao lista discentes" 403 "$TU" GET /api/discentes
verifica "professor cadastra discente (cria login)" 201 "$TP" POST /api/discentes '{"matricula":"A0002","nome":"Joao Aluno","email":"joao@ucsal.edu.br","telefone":"71 8888","cursoId":1}'
verifica "novo discente faz login (senha = matricula)" 200 "" POST /api/auth/login '{"login":"A0002","senha":"A0002"}'
verifica "discente em curso inexistente" 404 "$TP" POST /api/discentes '{"matricula":"A0003","nome":"X","email":"x@ucsal.edu.br","telefone":"71","cursoId":999}'
verifica "professor cadastra discente A0003" 201 "$TP" POST /api/discentes '{"matricula":"A0003","nome":"Ana Aluna","email":"ana@ucsal.edu.br","telefone":"71 7777","cursoId":1}'
TJ=$(tok A0002 A0002)

echo "== Disciplinas (ms-disciplina -> ms-docente e ms-curso)"
verifica "professor cadastra disciplina" 201 "$TP" POST /api/disciplinas '{"sigla":"ARQ","descricao":"Arquitetura de Software","cursoId":1,"cargaHoraria":60}'
verifica "professor cadastra 2a disciplina" 201 "$TP" POST /api/disciplinas '{"sigla":"BD","descricao":"Banco de Dados","cursoId":1,"cargaHoraria":60}'
verifica "outra docente cadastra disciplina" 201 "$TM" POST /api/disciplinas '{"sigla":"RED","descricao":"Redes","cursoId":1,"cargaHoraria":60}'
verifica "aluno nao lista disciplinas" 403 "$TU" GET /api/disciplinas

echo "== Monitorias (orquestrador: ms-disciplina + ms-discente + ms-monitoria)"
verifica "monitoria de 50 minutos (docente vem do token)" 201 "$TP" POST /api/monitorias "{\"discenteId\":1,\"disciplinaId\":1,$MON}"
confere "docenteId preenchido automaticamente" "d['docenteId']" "1"
verifica "monitoria de 60 minutos" 422 "$TP" POST /api/monitorias '{"discenteId":2,"disciplinaId":1,"diasSemana":["MONDAY"],"horaInicio":"14:00","horaFim":"15:00","dataInicio":"2026-08-03","dataFim":"2026-12-10"}'
verifica "discente com 2 monitorias no semestre" 422 "$TP" POST /api/monitorias '{"discenteId":1,"disciplinaId":2,"diasSemana":["FRIDAY"],"horaInicio":"10:00","horaFim":"10:50","dataInicio":"2026-08-03","dataFim":"2026-12-10"}'
verifica "disciplina de outro docente" 403 "$TP" POST /api/monitorias "{\"discenteId\":2,\"disciplinaId\":3,$MON}"
verifica "inativar discente A0003" 200 "$TP" PATCH /api/discentes/3/inativar '{"motivo":"Trancou"}'
verifica "discente inativo" 422 "$TP" POST /api/monitorias "{\"discenteId\":3,\"disciplinaId\":2,$MON}"
verifica "aluno nao cadastra monitoria" 403 "$TU" POST /api/monitorias '{}'
verifica "aluno lista as suas monitorias" 200 "$TU" GET /api/monitorias
confere "monitorias do aluno" "len(d)" "1"
verifica "outra docente lista as suas monitorias" 200 "$TM" GET /api/monitorias
confere "monitorias da outra docente" "len(d)" "0"
verifica "outra docente nao ve monitoria alheia" 403 "$TM" GET /api/monitorias/1
verifica "outra docente nao inativa monitoria alheia" 403 "$TM" PATCH /api/monitorias/1/inativar '{"motivo":"x"}'

echo "== Relatorio da monitoria (orquestrador + ms-relatorio -> ms-monitoria)"
verifica "aluno que nao e o monitor nao cadastra relatorio" 403 "$TJ" POST /api/relatorios-monitoria '{"monitoriaId":1,"tipo":"PRESENCIAL","localAtuacao":"Sala 1"}'
verifica "monitor cadastra relatorio" 201 "$TU" POST /api/relatorios-monitoria '{"monitoriaId":1,"tipo":"PRESENCIAL","localAtuacao":"Sala 12","frequencia":[{"data":"2026-08-03","alunoNome":"Joao","alunoMatricula":"A0002","presente":true}],"consideracoesFinais":"Ok"}'
verifica "professor nao cadastra relatorio" 403 "$TP" POST /api/relatorios-monitoria '{}'
verifica "docente responsavel ve o relatorio" 200 "$TP" GET /api/relatorios-monitoria/por-monitoria/1
verifica "outra docente nao ve o relatorio" 403 "$TM" GET /api/relatorios-monitoria/1
verifica "PDF 11.1 relatorio final (monitor)" 200 "$TU" GET /api/relatorios/monitorias/1/final
verifica "PDF 11.1 negado para outra docente" 403 "$TM" GET /api/relatorios/monitorias/1/final

echo "== Relatorios gerenciais em PDF (ms-relatorio-gerencial)"
verifica "PDF 5.1 estrutura academica (admin)" 200 "$TA" GET /api/relatorios/estrutura-academica
verifica "PDF 5.2 docentes (admin)" 200 "$TA" GET "/api/relatorios/docentes?status=ATIVO"
verifica "PDF 9.1 minhas monitorias (professor)" 200 "$TP" GET /api/relatorios/minhas-monitorias
verifica "PDF 9.1 negado para o admin (nao e docente)" 403 "$TA" GET /api/relatorios/minhas-monitorias
verifica "PDF 5.1 negado para o professor" 403 "$TP" GET /api/relatorios/estrutura-academica

echo "== Historico de status (/api/historico/{ENTIDADE}/{id})"
verifica "historico do docente 2" 200 "$TA" GET /api/historico/DOCENTE/2
confere "alteracoes de status do docente 2" "len(d)" "2"
verifica "historico do discente 3" 200 "$TP" GET /api/historico/DISCENTE/3
verifica "aluno nao ve historico" 403 "$TU" GET /api/historico/DOCENTE/2

echo "== Regras de exclusao entre servicos"
verifica "excluir disciplina com monitoria" 422 "$TP" DELETE /api/disciplinas/1
verifica "excluir disciplina sem monitoria" 204 "$TP" DELETE /api/disciplinas/2
verifica "excluir curso com discentes (ms-curso -> ms-discente)" 422 "$TA" DELETE /api/cursos/1
verifica "excluir curso sem vinculos" 204 "$TA" DELETE /api/cursos/6
verifica "excluir CA com cursos (ms-centro-academico -> ms-curso)" 422 "$TA" DELETE /api/centros-academicos/2
verifica "excluir IES com CA (ms-ies -> ms-centro-academico)" 422 "$TA" DELETE /api/ies/1

echo "== Auditoria (ms-auditoria)"
sleep 1
verifica "admin consulta a auditoria" 200 "$TA" GET "/api/auditoria?size=200"
confere "ha registros de auditoria" "d['totalElements'] > 50" "True"
verifica "filtro por usuario" 200 "$TA" GET "/api/auditoria?usuario=D0002"
confere "registros so da D0002" "all(l['usuarioLogin']=='D0002' for l in d['content']) and len(d['content'])>0" "True"
verifica "professor nao consulta a auditoria" 403 "$TP" GET /api/auditoria

rm -f "$R"
echo; echo "Resultado: $OK OK, $FALHA falha(s)"; [ $FALHA -eq 0 ]
