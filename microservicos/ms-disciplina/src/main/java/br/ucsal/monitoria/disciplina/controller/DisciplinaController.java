package br.ucsal.monitoria.disciplina.controller;

import br.ucsal.monitoria.disciplina.dto.DisciplinaDto;
import br.ucsal.monitoria.disciplina.dto.StatusDto;
import br.ucsal.monitoria.disciplina.model.Status;
import br.ucsal.monitoria.disciplina.service.DisciplinaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** ADMINISTRADOR e COLABORADOR. O colaborador ve e altera somente as disciplinas que leciona. */
@RestController
@RequestMapping("/api/disciplinas")
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'COLABORADOR')")
public class DisciplinaController {

    private final DisciplinaService service;

    public DisciplinaController(DisciplinaService service) {
        this.service = service;
    }

    /** Filtros opcionais: ?cursoId=1, ?docenteId=1 e ?status=ATIVO|INATIVO */
    @GetMapping
    public List<DisciplinaDto.Response> listar(@RequestParam(required = false) Long cursoId,
                                               @RequestParam(required = false) Long docenteId,
                                               @RequestParam(required = false) Status status) {
        return service.listar(cursoId, docenteId, status);
    }

    @GetMapping("/{id}")
    public DisciplinaDto.Response buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    /** Historico de ativacoes/inativacoes com motivo. */
    @GetMapping("/{id}/historico")
    public List<StatusDto.HistoricoResponse> historico(@PathVariable Long id) {
        return service.historico(id);
    }

    /** O docente da disciplina e o usuario logado (consultado no ms-docente). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DisciplinaDto.Response criar(@Valid @RequestBody DisciplinaDto.Request req) {
        return service.criar(req);
    }

    @PutMapping("/{id}")
    public DisciplinaDto.Response atualizar(@PathVariable Long id, @Valid @RequestBody DisciplinaDto.Request req) {
        return service.atualizar(id, req);
    }

    @PatchMapping("/{id}/inativar")
    public DisciplinaDto.Response inativar(@PathVariable Long id, @Valid @RequestBody StatusDto.MotivoRequest req) {
        return service.alterarStatus(id, Status.INATIVO, req.motivo());
    }

    @PatchMapping("/{id}/ativar")
    public DisciplinaDto.Response ativar(@PathVariable Long id, @Valid @RequestBody StatusDto.MotivoRequest req) {
        return service.alterarStatus(id, Status.ATIVO, req.motivo());
    }

    /** So exclui se nao houver historico vinculado; caso contrario retorna 422 pedindo para inativar. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
