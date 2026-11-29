package br.ucsal.monitoria.centroacademico.controller;

import br.ucsal.monitoria.centroacademico.dto.CentroAcademicoDto;
import br.ucsal.monitoria.centroacademico.dto.StatusDto;
import br.ucsal.monitoria.centroacademico.model.Status;
import br.ucsal.monitoria.centroacademico.service.CentroAcademicoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/centros-academicos")
public class CentroAcademicoController {

    private final CentroAcademicoService service;

    public CentroAcademicoController(CentroAcademicoService service) {
        this.service = service;
    }
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public List<CentroAcademicoDto.Response> listar(@RequestParam(required = false) Long iesId,
                                                    @RequestParam(required = false) Status status) {
        return service.listar(iesId, status);
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public CentroAcademicoDto.Response buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @GetMapping("/{id}/historico")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'COLABORADOR')")
    public List<StatusDto.HistoricoResponse> historico(@PathVariable Long id) {
        return service.historico(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public CentroAcademicoDto.Response criar(@Valid @RequestBody CentroAcademicoDto.Request req) {
        return service.criar(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public CentroAcademicoDto.Response atualizar(@PathVariable Long id, @Valid @RequestBody CentroAcademicoDto.Request req) {
        return service.atualizar(id, req);
    }

    @PatchMapping("/{id}/inativar")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public CentroAcademicoDto.Response inativar(@PathVariable Long id, @Valid @RequestBody StatusDto.MotivoRequest req) {
        return service.alterarStatus(id, Status.INATIVO, req.motivo());
    }

    @PatchMapping("/{id}/ativar")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public CentroAcademicoDto.Response ativar(@PathVariable Long id, @Valid @RequestBody StatusDto.MotivoRequest req) {
        return service.alterarStatus(id, Status.ATIVO, req.motivo());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
