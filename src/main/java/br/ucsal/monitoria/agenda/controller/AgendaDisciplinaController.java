package br.ucsal.monitoria.agenda.controller;

import br.ucsal.monitoria.agenda.dto.*;
import br.ucsal.monitoria.agenda.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/** Disciplinas do estudante e tudo o que pertence a cada uma (cronograma, frequencia, notas). */
@RestController
@RequestMapping("/api/agenda/disciplinas")
@RequiredArgsConstructor
public class AgendaDisciplinaController {

    private final DisciplinaEstudanteService disciplinaService;
    private final AlteracaoCronogramaService alteracaoService;
    private final FrequenciaService frequenciaService;
    private final NotasService notasService;

    // ---------- RF02 / RF03 / RF04 ----------
    @GetMapping
    public List<DisciplinaEstudanteDto.Response> listar() {
        return disciplinaService.listar();
    }

    @GetMapping("/grade-horaria")
    public List<DisciplinaEstudanteDto.GradeItem> gradeHoraria() {
        return disciplinaService.gradeHoraria();
    }

    @GetMapping("/{id}")
    public DisciplinaEstudanteDto.Response buscar(@PathVariable Long id) {
        return disciplinaService.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DisciplinaEstudanteDto.Response criar(@Valid @RequestBody DisciplinaEstudanteDto.Request req) {
        return disciplinaService.criar(req);
    }

    @PutMapping("/{id}")
    public DisciplinaEstudanteDto.Response atualizar(@PathVariable Long id,
                                                     @Valid @RequestBody DisciplinaEstudanteDto.Request req) {
        return disciplinaService.atualizar(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        disciplinaService.excluir(id);
        return ResponseEntity.noContent().build();
    }

    // ---------- RF08: cancelamentos e reposicoes ----------
    @GetMapping("/{id}/alteracoes")
    public List<CalendarioDto.AlteracaoResponse> alteracoes(@PathVariable Long id) {
        return alteracaoService.listar(id);
    }

    @PostMapping("/{id}/alteracoes")
    @ResponseStatus(HttpStatus.CREATED)
    public List<CalendarioDto.AlteracaoResponse> criarAlteracao(@PathVariable Long id,
                                                                @Valid @RequestBody CalendarioDto.AlteracaoRequest req) {
        return alteracaoService.criar(id, req);
    }

    // ---------- RF09 a RF12: frequencia ----------
    /** Aulas no intervalo (padrao: do inicio da disciplina ate hoje), com presenca/falta de cada uma. */
    @GetMapping("/{id}/aulas")
    public List<CalendarioDto.AulaResponse> aulas(@PathVariable Long id,
                                                  @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
                                                  @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return frequenciaService.aulas(id, inicio, fim);
    }

    /** Registra ou corrige a presenca/falta de uma aula. */
    @PutMapping("/{id}/presencas")
    public FrequenciaDto.PresencaResponse registrarPresenca(@PathVariable Long id,
                                                            @Valid @RequestBody FrequenciaDto.PresencaRequest req) {
        return frequenciaService.registrar(id, req);
    }

    @GetMapping("/{id}/frequencia")
    public FrequenciaDto.Resumo frequencia(@PathVariable Long id) {
        return frequenciaService.resumo(id);
    }

    // ---------- RF17: notas ----------
    @GetMapping("/{id}/notas")
    public NotasDto.Desempenho notas(@PathVariable Long id) {
        return notasService.desempenho(id);
    }
}
