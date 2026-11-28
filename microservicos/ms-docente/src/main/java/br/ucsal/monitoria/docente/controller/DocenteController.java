package br.ucsal.monitoria.docente.controller;

import br.ucsal.monitoria.docente.dto.DocenteDto;
import br.ucsal.monitoria.docente.dto.StatusDto;
import br.ucsal.monitoria.docente.model.Status;
import br.ucsal.monitoria.docente.service.DocenteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Cadastro de docentes: somente ADMINISTRADOR (sem DELETE: docente so e inativado). */
@RestController
@RequestMapping("/api/docentes")
public class DocenteController {

    private final DocenteService service;

    public DocenteController(DocenteService service) {
        this.service = service;
    }

    /** Filtros opcionais: ?status=ATIVO|INATIVO e ?centroAcademicoId= (usado pelo ms-centro-academico) */
    @GetMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<DocenteDto.Response> listar(@RequestParam(required = false) Status status,
                                            @RequestParam(required = false) Long centroAcademicoId) {
        return service.listar(status, centroAcademicoId);
    }

    /** Cadastro de docente do usuario logado (usado pelo ms-disciplina). */
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public DocenteDto.Response meu() {
        return service.meu();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public DocenteDto.Response buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @GetMapping("/{id}/historico")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<StatusDto.HistoricoResponse> historico(@PathVariable Long id) {
        return service.historico(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public DocenteDto.Response criar(@Valid @RequestBody DocenteDto.Request req) {
        return service.criar(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public DocenteDto.Response atualizar(@PathVariable Long id, @Valid @RequestBody DocenteDto.Request req) {
        return service.atualizar(id, req);
    }

    @PatchMapping("/{id}/inativar")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public DocenteDto.Response inativar(@PathVariable Long id, @Valid @RequestBody StatusDto.MotivoRequest req) {
        return service.alterarStatus(id, Status.INATIVO, req.motivo());
    }

    @PatchMapping("/{id}/ativar")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public DocenteDto.Response ativar(@PathVariable Long id, @Valid @RequestBody StatusDto.MotivoRequest req) {
        return service.alterarStatus(id, Status.ATIVO, req.motivo());
    }
}
