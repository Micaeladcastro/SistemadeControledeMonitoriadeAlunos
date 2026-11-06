package br.ucsal.monitoria.agenda.controller;

import br.ucsal.monitoria.agenda.dto.*;
import br.ucsal.monitoria.agenda.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/** Visoes gerais da agenda: calendario, frequencia e notas de todas as disciplinas, alertas. */
@RestController
@RequestMapping("/api/agenda")
@RequiredArgsConstructor
public class AgendaController {

    private final CalendarioService calendarioService;
    private final FrequenciaService frequenciaService;
    private final AlteracaoCronogramaService alteracaoService;
    private final NotasService notasService;
    private final AlertaService alertaService;

    /** RF05 / RF07. Ex.: ?visao=MENSAL&data=2026-11-01, ?visao=SEMANAL, ?visao=PERIODO&inicio=...&fim=... */
    @GetMapping("/calendario")
    public CalendarioDto.Calendario calendario(
            @RequestParam(defaultValue = "MENSAL") CalendarioDto.Visao visao,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return calendarioService.calendario(visao, data, inicio, fim);
    }

    /** RF10 a RF12 para todas as disciplinas. */
    @GetMapping("/frequencia")
    public List<FrequenciaDto.Resumo> frequencia() {
        return frequenciaService.resumos();
    }

    @DeleteMapping("/presencas/{id}")
    public ResponseEntity<Void> excluirPresenca(@PathVariable Long id) {
        frequenciaService.excluir(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/alteracoes/{id}")
    public ResponseEntity<Void> excluirAlteracao(@PathVariable Long id) {
        alteracaoService.excluir(id);
        return ResponseEntity.noContent().build();
    }

    /** RF17 para todas as disciplinas. */
    @GetMapping("/notas")
    public List<NotasDto.Desempenho> notas() {
        return notasService.desempenhos();
    }

    /** RF18: prazos proximos (padrao: 3 dias) ou vencidos e frequencia proxima do limite. */
    @GetMapping("/alertas")
    public List<AlertaDto> alertas(@RequestParam(required = false) Integer diasAntecedencia) {
        return alertaService.alertas(diasAntecedencia);
    }
}
