package br.ucsal.monitoria.agenda.controller;

import br.ucsal.monitoria.agenda.dto.AtividadeDto;
import br.ucsal.monitoria.agenda.entity.StatusAtividade;
import br.ucsal.monitoria.agenda.service.AtividadeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/** RF13 a RF16: provas, avaliacoes, trabalhos e atividades. */
@RestController
@RequestMapping("/api/agenda/atividades")
@RequiredArgsConstructor
public class AtividadeController {

    private final AtividadeService service;

    /** Filtros opcionais: disciplinaId, status, intervalo de datas e atrasadas=true|false. */
    @GetMapping
    public List<AtividadeDto.Response> listar(
            @RequestParam(required = false) Long disciplinaId,
            @RequestParam(required = false) StatusAtividade status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
            @RequestParam(required = false) Boolean atrasadas) {
        return service.listar(disciplinaId, status, inicio, fim, atrasadas);
    }

    @GetMapping("/{id}")
    public AtividadeDto.Response buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AtividadeDto.Response criar(@Valid @RequestBody AtividadeDto.Request req) {
        return service.criar(req);
    }

    @PutMapping("/{id}")
    public AtividadeDto.Response atualizar(@PathVariable Long id, @Valid @RequestBody AtividadeDto.Request req) {
        return service.atualizar(id, req);
    }

    /** RF15: {"status": "CONCLUIDA"} ou {"status": "PENDENTE"}. */
    @PatchMapping("/{id}/status")
    public AtividadeDto.Response alterarStatus(@PathVariable Long id, @Valid @RequestBody AtividadeDto.StatusRequest req) {
        return service.alterarStatus(id, req.status());
    }

    /** RF16: {"nota": 8.5}; {"nota": null} apaga a nota. */
    @PutMapping("/{id}/nota")
    public AtividadeDto.Response lancarNota(@PathVariable Long id, @Valid @RequestBody AtividadeDto.NotaRequest req) {
        return service.lancarNota(id, req.nota());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
