package br.ucsal.monitoria.discente.controller;

import br.ucsal.monitoria.discente.dto.DiscenteDto;
import br.ucsal.monitoria.discente.dto.StatusDto;
import br.ucsal.monitoria.discente.model.Status;
import br.ucsal.monitoria.discente.service.DiscenteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Cadastro de discentes: ADMINISTRADOR e COLABORADOR (sem DELETE: discente so e inativado). */
@RestController
@RequestMapping("/api/discentes")
public class DiscenteController {

    private final DiscenteService service;

    public DiscenteController(DiscenteService service) {
        this.service = service;
    }

    /** Filtros opcionais: ?cursoId=1 e ?status=ATIVO|INATIVO */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'COLABORADOR')")
    public List<DiscenteDto.Response> listar(@RequestParam(required = false) Long cursoId,
                                             @RequestParam(required = false) Status status) {
        return service.listar(cursoId, status);
    }

    /** Cadastro de discente do usuario logado (o proprio aluno). */
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public DiscenteDto.Response meu() {
        return service.meu();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'COLABORADOR')")
    public DiscenteDto.Response buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @GetMapping("/{id}/historico")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'COLABORADOR')")
    public List<StatusDto.HistoricoResponse> historico(@PathVariable Long id) {
        return service.historico(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'COLABORADOR')")
    public DiscenteDto.Response criar(@Valid @RequestBody DiscenteDto.Request req) {
        return service.criar(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'COLABORADOR')")
    public DiscenteDto.Response atualizar(@PathVariable Long id, @Valid @RequestBody DiscenteDto.Request req) {
        return service.atualizar(id, req);
    }

    @PatchMapping("/{id}/inativar")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'COLABORADOR')")
    public DiscenteDto.Response inativar(@PathVariable Long id, @Valid @RequestBody StatusDto.MotivoRequest req) {
        return service.alterarStatus(id, Status.INATIVO, req.motivo());
    }

    @PatchMapping("/{id}/ativar")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'COLABORADOR')")
    public DiscenteDto.Response ativar(@PathVariable Long id, @Valid @RequestBody StatusDto.MotivoRequest req) {
        return service.alterarStatus(id, Status.ATIVO, req.motivo());
    }
}
