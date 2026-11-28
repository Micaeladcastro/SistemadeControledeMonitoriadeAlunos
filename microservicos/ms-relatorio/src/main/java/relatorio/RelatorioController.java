package relatorio;

import com.lowagie.text.Document;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayOutputStream;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

@RestController
@RequestMapping({"/relatorios", "/api/relatorios-monitoria"})
@RequiredArgsConstructor
@Transactional
public class RelatorioController {

    private static final String MONITORIA_URL = "http://ms-monitoria/api/monitorias/{id}";
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    private final RelatorioRepository repo;
    private final HistoricoRepository historico;
    private final RestTemplate restTemplate;

    public record Frequencia(
            @NotNull LocalDate data,
            @NotBlank String alunoNome,
            String alunoMatricula,
            boolean presente) {}

    public record Request(
            @NotNull @Positive Long monitoriaId,
            @NotNull TipoMonitoria tipo,
            @NotBlank @Size(max = 200) String localAtuacao,
            String ocorrencias,
            java.util.List<@Valid Frequencia> frequencia,
            String consideracoesFinais) {}

    public record Motivo(@NotBlank String motivo) {}

    /** Recorte da resposta do servico monitoria (campos extras sao ignorados). */
    public record MonitoriaRemota(
            Long id,
            Status status,
            Long docenteId,
            Long discenteId,
            Long disciplinaId,
            String semestre,
            Set<DayOfWeek> diasSemana,
            LocalTime horaInicio,
            LocalTime horaFim,
            LocalDate dataInicio,
            LocalDate dataFim) {}

    @GetMapping
    public java.util.List<RelatorioMonitoria> listar() {
        return repo.findAll();
    }

    @GetMapping("/{id}")
    public RelatorioMonitoria buscar(@PathVariable Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Relatorio nao encontrado"));
    }

    @GetMapping("/por-monitoria/{id}")
    public RelatorioMonitoria porMonitoria(@PathVariable Long id) {
        return repo.findByMonitoriaId(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Relatorio da monitoria nao encontrado"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RelatorioMonitoria criar(@Valid @RequestBody Request r) {
        validarMonitoria(r.monitoriaId());
        if (repo.findByMonitoriaId(r.monitoriaId()).isPresent()) {
            throw erro("Esta monitoria ja possui relatorio. Edite o relatorio existente.");
        }
        RelatorioMonitoria m = new RelatorioMonitoria();
        m.setMonitoriaId(r.monitoriaId());
        return preencher(m, r);
    }

    @PutMapping("/{id}")
    public RelatorioMonitoria atualizar(@PathVariable Long id, @Valid @RequestBody Request r) {
        RelatorioMonitoria m = buscar(id);
        if (m.getStatus() != Status.ATIVO) {
            throw erro("Relatorio inativo nao pode ser editado. Reative-o antes.");
        }
        return preencher(m, r);
    }

    /** A monitoria precisa existir e estar ativa (consulta o servico monitoria via Eureka). */
    private void validarMonitoria(Long id) {
        try {
            MonitoriaRemota m = restTemplate.getForObject(MONITORIA_URL, MonitoriaRemota.class, id);
            if (m == null || m.status() != Status.ATIVO) {
                throw erro("A monitoria esta cancelada");
            }
        } catch (HttpClientErrorException.NotFound e) {
            throw erro("Monitoria inexistente");
        } catch (RestClientException | IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Servico de monitoria indisponivel", e);
        }
    }

    /** Usada so para enriquecer o PDF: se o servico estiver fora, o PDF sai sem o bloco da monitoria. */
    private MonitoriaRemota consultarMonitoria(Long id) {
        try {
            return restTemplate.getForObject(MONITORIA_URL, MonitoriaRemota.class, id);
        } catch (RestClientException | IllegalStateException e) {
            return null;
        }
    }

    private RelatorioMonitoria preencher(RelatorioMonitoria m, Request r) {
        m.setTipo(r.tipo());
        m.setLocalAtuacao(r.localAtuacao().trim());
        m.setOcorrencias(r.ocorrencias());
        m.setConsideracoesFinais(r.consideracoesFinais());
        m.getFrequencia().clear();
        if (r.frequencia() != null) {
            for (Frequencia f : r.frequencia()) {
                m.getFrequencia().add(new RegistroFrequencia(f.data(), f.alunoNome(), f.alunoMatricula(), f.presente()));
            }
        }
        return repo.save(m);
    }

    @PatchMapping("/{id}/ativar")
    public RelatorioMonitoria ativar(@PathVariable Long id, @Valid @RequestBody Motivo r) {
        return alterarStatus(id, Status.ATIVO, r);
    }

    @PatchMapping("/{id}/inativar")
    public RelatorioMonitoria inativar(@PathVariable Long id, @Valid @RequestBody Motivo r) {
        return alterarStatus(id, Status.INATIVO, r);
    }

    private RelatorioMonitoria alterarStatus(Long id, Status novo, Motivo r) {
        RelatorioMonitoria m = buscar(id);
        if (m.getStatus() == novo) {
            throw erro("O relatorio ja esta " + novo);
        }
        historico.save(new HistoricoStatus(id, m.getStatus(), novo, r.motivo()));
        m.setStatus(novo);
        return repo.save(m);
    }

    @GetMapping("/{id}/historico")
    public java.util.List<HistoricoStatus> historico(@PathVariable Long id) {
        buscar(id);
        return historico.findByEntidadeIdOrderByDataHoraDesc(id);
    }

    /** PDF 11.1: relatorio final da monitoria. Sem "produces" para nao dar 406 com Accept diferente de PDF. */
    @GetMapping("/monitorias/{id}/final")
    public ResponseEntity<byte[]> pdf(@PathVariable Long id) throws Exception {
        RelatorioMonitoria rel = porMonitoria(id);
        MonitoriaRemota mon = consultarMonitoria(id);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document();
        PdfWriter.getInstance(doc, out);
        doc.open();

        Paragraph titulo = new Paragraph("Relatório final de monitoria #" + id,
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16));
        titulo.setSpacingAfter(12);
        doc.add(titulo);

        if (mon != null) {
            doc.add(secao("Dados da monitoria"));
            doc.add(new Paragraph("Semestre: " + Objects.toString(mon.semestre(), "-")
                    + " | Período: " + data(mon.dataInicio()) + " a " + data(mon.dataFim())));
            doc.add(new Paragraph("Dias: " + dias(mon.diasSemana())
                    + " | Horário: " + Objects.toString(mon.horaInicio(), "-") + " às " + Objects.toString(mon.horaFim(), "-")));
            doc.add(new Paragraph("Docente (ID): " + mon.docenteId()
                    + " | Discente (ID): " + mon.discenteId()
                    + " | Disciplina (ID): " + mon.disciplinaId()));
        }

        doc.add(secao("Relatório"));
        doc.add(new Paragraph("Tipo: " + rel.getTipo() + " | Local: " + rel.getLocalAtuacao()
                + " | Status: " + rel.getStatus()));
        doc.add(new Paragraph("Ocorrências: " + Objects.toString(rel.getOcorrencias(), "")));

        doc.add(secao("Frequência"));
        long presentes = rel.getFrequencia().stream().filter(RegistroFrequencia::isPresente).count();
        doc.add(new Paragraph("Presentes: " + presentes + " de " + rel.getFrequencia().size() + " registros"));
        for (RegistroFrequencia f : rel.getFrequencia()) {
            String matricula = f.getAlunoMatricula() == null || f.getAlunoMatricula().isBlank()
                    ? "" : " (" + f.getAlunoMatricula() + ")";
            doc.add(new Paragraph(data(f.getData()) + " - " + f.getAlunoNome() + matricula
                    + " - " + (f.isPresente() ? "Presente" : "Ausente")));
        }

        doc.add(secao("Considerações finais"));
        doc.add(new Paragraph(Objects.toString(rel.getConsideracoesFinais(), "")));
        doc.close();

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=relatorio-" + id + ".pdf")
                .body(out.toByteArray());
    }

    private Paragraph secao(String texto) {
        Paragraph p = new Paragraph(texto, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12));
        p.setSpacingBefore(10);
        p.setSpacingAfter(4);
        return p;
    }

    private String data(LocalDate d) {
        return d == null ? "-" : d.format(DATA);
    }

    private String dias(Set<DayOfWeek> dias) {
        if (dias == null || dias.isEmpty()) {
            return "-";
        }
        return new TreeSet<>(dias).stream()
                .map(d -> d.getDisplayName(TextStyle.FULL, PT_BR))
                .collect(Collectors.joining(", "));
    }

    /** Regra de negocio violada: 422 (mesmo codigo do monolito). */
    private ResponseStatusException erro(String mensagem) {
        return new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, mensagem);
    }
}
