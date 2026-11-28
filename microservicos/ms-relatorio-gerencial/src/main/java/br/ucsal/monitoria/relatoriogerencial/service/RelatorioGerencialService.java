package br.ucsal.monitoria.relatoriogerencial.service;

import br.ucsal.monitoria.relatoriogerencial.client.ServicosClient;
import br.ucsal.monitoria.relatoriogerencial.report.PdfBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Relatorios 5.1, 5.2 e 9.1 do monolito. Os dados vem dos microservicos donos de cada cadastro:
 * ms-ies, ms-centro-academico, ms-curso, ms-docente, ms-discente, ms-disciplina, ms-monitoria e ms-relatorio.
 */
@Service
public class RelatorioGerencialService {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Locale PT_BR = Locale.of("pt", "BR");
    private static final String[] CABECALHO_MONITORIA =
            {"#", "Discente", "Matricula", "Disciplina", "Semestre", "Dias", "Horario", "Periodo"};

    private final ServicosClient servicos;
    private final String msIes, msCa, msCurso, msDocente, msDiscente, msDisciplina, msMonitoria, msRelatorio;

    public RelatorioGerencialService(ServicosClient servicos,
                                     @Value("${app.servicos.ies}") String msIes,
                                     @Value("${app.servicos.centro-academico}") String msCa,
                                     @Value("${app.servicos.curso}") String msCurso,
                                     @Value("${app.servicos.docente}") String msDocente,
                                     @Value("${app.servicos.discente}") String msDiscente,
                                     @Value("${app.servicos.disciplina}") String msDisciplina,
                                     @Value("${app.servicos.monitoria}") String msMonitoria,
                                     @Value("${app.servicos.relatorio}") String msRelatorio) {
        this.servicos = servicos;
        this.msIes = msIes;
        this.msCa = msCa;
        this.msCurso = msCurso;
        this.msDocente = msDocente;
        this.msDiscente = msDiscente;
        this.msDisciplina = msDisciplina;
        this.msMonitoria = msMonitoria;
        this.msRelatorio = msRelatorio;
    }

    /** 5.1: IES, Centros Academicos e Cursos com as respectivas vinculacoes. */
    public byte[] estruturaAcademica(String emissor) {
        var ies = servicos.lista(msIes, "/api/ies");
        var cas = servicos.lista(msCa, "/api/centros-academicos");
        var cursos = servicos.lista(msCurso, "/api/cursos");

        PdfBuilder pdf = new PdfBuilder("Relatorio da Estrutura Academica", "Administrador " + emissor, false);
        ies.stream().sorted(Comparator.comparing(i -> texto(i, "nome"))).forEach(i -> {
            pdf.secao(texto(i, "sigla") + " - " + texto(i, "nome") + " [" + texto(i, "status") + "]")
                    .campo("E-mail", texto(i, "email"))
                    .campo("Telefone", texto(i, "telefone"))
                    .campo("Reitor(a)", texto(i, "reitor"))
                    .campo("Cadastrada em", data(texto(i, "dataCadastro")));
            if (i.get("proReitorias") instanceof List<?> pros && !pros.isEmpty()) {
                pdf.tabela(new String[]{"Pro-Reitoria", "Nomeado(a)", "Data da nomeacao"},
                        pros.stream().map(o -> (Map<?, ?>) o).map(p -> new Object[]{p.get("nome"), p.get("nomeado"),
                                data(p.get("dataNomeacao") == null ? null : p.get("dataNomeacao").toString())}).toList());
            }
            List<Object[]> linhas = new ArrayList<>();
            cas.stream().filter(ca -> Objects.equals(numero(ca, "iesId"), numero(i, "id")))
                    .sorted(Comparator.comparing(ca -> texto(ca, "nome"))).forEach(ca -> {
                        var doCa = cursos.stream()
                                .filter(c -> Objects.equals(numero(c, "centroAcademicoId"), numero(ca, "id"))).toList();
                        String nomeCa = texto(ca, "sigla") + " - " + texto(ca, "nome");
                        if (doCa.isEmpty()) {
                            linhas.add(new Object[]{nomeCa, texto(ca, "coordenador"), texto(ca, "status"), null, null, null, null});
                        }
                        for (var c : doCa) {
                            String turnos = c.get("turnos") instanceof List<?> t
                                    ? t.stream().map(String::valueOf).sorted().collect(Collectors.joining(", ")) : null;
                            linhas.add(new Object[]{nomeCa, texto(ca, "coordenador"), texto(ca, "status"),
                                    texto(c, "sigla") + " - " + texto(c, "descricao"), texto(c, "coordenador"),
                                    turnos, texto(c, "status")});
                        }
                    });
            pdf.tabela(new String[]{"Centro Academico", "Coordenador(a) CA", "Status CA", "Curso",
                    "Coordenador(a) curso", "Turnos", "Status curso"}, linhas);
        });
        return pdf.gerar();
    }

    /** 5.2: Docentes com o CA vinculado, separando ativos de inativos (ou filtrando por status). */
    public byte[] docentes(String status, String emissor) {
        var docentes = servicos.lista(msDocente, "/api/docentes");
        Map<Long, String> iesPorCa = servicos.lista(msCa, "/api/centros-academicos").stream()
                .collect(Collectors.toMap(ca -> numero(ca, "id"), ca -> texto(ca, "iesSigla"), (a, b) -> a));

        PdfBuilder pdf = new PdfBuilder("Relatorio de Docentes", "Administrador " + emissor, true);
        for (String s : status == null ? List.of("ATIVO", "INATIVO") : List.of(status.toUpperCase())) {
            var lista = docentes.stream().filter(d -> s.equals(texto(d, "status")))
                    .sorted(Comparator.comparing(d -> texto(d, "nome"))).toList();
            pdf.secao("Docentes " + ("ATIVO".equals(s) ? "ativos" : "inativos") + " (" + lista.size() + ")");
            pdf.tabela(new String[]{"Matricula", "Nome", "E-mail", "Telefone", "Centro Academico", "IES", "Cadastro"},
                    lista.stream().map(d -> new Object[]{texto(d, "matricula"), texto(d, "nome"), texto(d, "email"),
                            texto(d, "telefone"), texto(d, "centroAcademicoSigla"),
                            iesPorCa.get(numero(d, "centroAcademicoId")), data(texto(d, "dataCadastro"))}).toList());
        }
        return pdf.gerar();
    }

    /** 9.1: Monitorias ativas, finalizadas por semestre, canceladas e relatorios das monitorias do colaborador. */
    public byte[] monitoriasDoColaborador(Long docenteIdDoToken, String emissor) {
        Map<String, Object> docente = servicos.objeto(msDocente, "/api/docentes/me");
        Long docenteId = docenteIdDoToken != null ? docenteIdDoToken : numero(docente, "id");

        var monitorias = servicos.lista(msMonitoria, "/api/monitorias?docenteId={id}", docenteId).stream()
                .sorted(Comparator.comparing((Map<String, Object> m) -> texto(m, "dataInicio")).reversed()).toList();
        Map<Long, Map<String, Object>> discentes = porId(servicos.lista(msDiscente, "/api/discentes"));
        Map<Long, Map<String, Object>> disciplinas = porId(servicos.lista(msDisciplina, "/api/disciplinas"));
        Set<Long> ids = monitorias.stream().map(m -> numero(m, "id")).collect(Collectors.toSet());
        var relatorios = servicos.lista(msRelatorio, "/api/relatorios-monitoria").stream()
                .filter(r -> ids.contains(numero(r, "monitoriaId"))).toList();

        Function<Map<String, Object>, Object[]> linha = m -> {
            var disc = discentes.getOrDefault(numero(m, "discenteId"), Map.of());
            var dis = disciplinas.getOrDefault(numero(m, "disciplinaId"), Map.of());
            return new Object[]{m.get("id"), disc.get("nome"), disc.get("matricula"), dis.get("sigla"),
                    m.get("semestre"), dias(m.get("diasSemana")), hora(m, "horaInicio") + "-" + hora(m, "horaFim"),
                    data(texto(m, "dataInicio")) + " a " + data(texto(m, "dataFim"))};
        };

        PdfBuilder pdf = new PdfBuilder("Relatorio de Monitorias do Colaborador",
                "Colaborador " + emissor + " - Matricula " + docente.get("matricula"), true);

        pdf.secao("Monitorias ativas");
        pdf.tabela(CABECALHO_MONITORIA, monitorias.stream()
                .filter(m -> "ATIVO".equals(texto(m, "status")) && !finalizada(m)).map(linha).toList());

        pdf.secao("Monitorias finalizadas por semestre");
        Map<String, List<Map<String, Object>>> porSemestre = new TreeMap<>(Comparator.reverseOrder());
        monitorias.stream().filter(m -> "ATIVO".equals(texto(m, "status")) && finalizada(m))
                .forEach(m -> porSemestre.computeIfAbsent(texto(m, "semestre"), k -> new ArrayList<>()).add(m));
        if (porSemestre.isEmpty()) {
            pdf.texto("Nenhuma monitoria finalizada.");
        }
        porSemestre.forEach((semestre, lista) -> {
            pdf.campo("Semestre", semestre);
            pdf.tabela(CABECALHO_MONITORIA, lista.stream().map(linha).toList());
        });

        pdf.secao("Monitorias canceladas");
        pdf.tabela(CABECALHO_MONITORIA, monitorias.stream()
                .filter(m -> "INATIVO".equals(texto(m, "status"))).map(linha).toList());

        Map<Long, Map<String, Object>> monitoriaPorId = porId(monitorias);
        pdf.secao("Relatorios das monitorias");
        pdf.tabela(new String[]{"Monitoria", "Discente", "Disciplina", "Semestre", "Tipo", "Local", "Status relatorio"},
                relatorios.stream().map(r -> {
                    var m = monitoriaPorId.getOrDefault(numero(r, "monitoriaId"), Map.of());
                    var disc = discentes.getOrDefault(numero(m, "discenteId"), Map.of());
                    var dis = disciplinas.getOrDefault(numero(m, "disciplinaId"), Map.of());
                    return new Object[]{"#" + r.get("monitoriaId"), disc.get("nome"), dis.get("sigla"),
                            m.get("semestre"), r.get("tipo"), r.get("localAtuacao"), r.get("status")};
                }).toList());
        return pdf.gerar();
    }

    // ---------------------------------------------------------------- auxiliares

    private static boolean finalizada(Map<String, Object> m) {
        String fim = texto(m, "dataFim");
        return "FINALIZADA".equals(texto(m, "situacao")) || (fim != null && LocalDate.parse(fim).isBefore(LocalDate.now()));
    }

    private static Map<Long, Map<String, Object>> porId(List<Map<String, Object>> lista) {
        return lista.stream().filter(o -> numero(o, "id") != null)
                .collect(Collectors.toMap(o -> numero(o, "id"), o -> o, (a, b) -> a));
    }

    private static String texto(Map<?, ?> m, String campo) {
        Object v = m.get(campo);
        return v == null ? null : v.toString();
    }

    private static Long numero(Map<?, ?> m, String campo) {
        return m.get(campo) instanceof Number n ? n.longValue() : null;
    }

    private static String hora(Map<?, ?> m, String campo) {
        String h = texto(m, campo);
        return h != null && h.length() >= 5 ? h.substring(0, 5) : h;
    }

    /** Aceita "2026-08-03" ou "2026-08-03T10:00:00" e devolve "03/08/2026". */
    private static String data(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return valor.length() > 10 ? LocalDateTime.parse(valor).format(DATA) : LocalDate.parse(valor).format(DATA);
        } catch (Exception e) {
            return valor;
        }
    }

    private static String dias(Object dias) {
        if (!(dias instanceof List<?> lista)) {
            return null;
        }
        return lista.stream().map(d -> DayOfWeek.valueOf(d.toString())).sorted()
                .map(d -> d.getDisplayName(TextStyle.SHORT, PT_BR)).collect(Collectors.joining(", "));
    }
}
