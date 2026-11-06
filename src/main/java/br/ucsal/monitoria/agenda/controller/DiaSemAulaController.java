package br.ucsal.monitoria.agenda.controller;

import br.ucsal.monitoria.agenda.dto.CalendarioDto;
import br.ucsal.monitoria.agenda.service.DiaSemAulaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/** RF06: feriados, recessos e dias sem aula. */
@RestController
@RequestMapping("/api/agenda/dias-sem-aula")
@RequiredArgsConstructor
public class DiaSemAulaController {

    private final DiaSemAulaService service;

    @GetMapping
    public List<CalendarioDto.DiaSemAulaResponse> listar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return service.listar(inicio, fim);
    }

    @GetMapping("/{id}")
    public CalendarioDto.DiaSemAulaResponse buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CalendarioDto.DiaSemAulaResponse criar(@Valid @RequestBody CalendarioDto.DiaSemAulaRequest req) {
        return service.criar(req);
    }

    @PutMapping("/{id}")
    public CalendarioDto.DiaSemAulaResponse atualizar(@PathVariable Long id,
                                                      @Valid @RequestBody CalendarioDto.DiaSemAulaRequest req) {
        return service.atualizar(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
