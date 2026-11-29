package br.ucsal.monitoria.curso.controller;

import br.ucsal.monitoria.curso.dto.CursoDto;
import br.ucsal.monitoria.curso.dto.StatusDto;
import br.ucsal.monitoria.curso.model.Status;
import br.ucsal.monitoria.curso.service.CursoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Leitura: qualquer usuario logado. Escrita: somente ADMINISTRADOR. */
@RestController
@RequestMapping("/api/cursos")
public class CursoController {

    private final CursoService service;

    public CursoController(CursoService service) {
        this.service = service;
    }

    /** Filtros opcionais: ?centroAcademicoId=1 e ?status=ATIVO|INATIVO */
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public List<CursoDto.Response> listar(@RequestParam(required = false) Long centroAcademicoId,
                                          @RequestParam(required = false) Status status) {
        return service.listar(centroAcademicoId, status);
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public CursoDto.Response buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    /** Historico de ativacoes/inativacoes com motivo. */
    @GetMapping("/{id}/historico")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'COLABORADOR')")
    public List<StatusDto.HistoricoResponse> historico(@PathVariable Long id) {
        return service.historico(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public CursoDto.Response criar(@Valid @RequestBody CursoDto.Request req) {
        return service.criar(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public CursoDto.Response atualizar(@PathVariable Long id, @Valid @RequestBody CursoDto.Request req) {
        return service.atualizar(id, req);
    }

    @PatchMapping("/{id}/inativar")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public CursoDto.Response inativar(@PathVariable Long id, @Valid @RequestBody StatusDto.MotivoRequest req) {
        return service.alterarStatus(id, Status.INATIVO, req.motivo());
    }

    @PatchMapping("/{id}/ativar")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public CursoDto.Response ativar(@PathVariable Long id, @Valid @RequestBody StatusDto.MotivoRequest req) {
        return service.alterarStatus(id, Status.ATIVO, req.motivo());
    }

    /** So exclui se nao houver historico vinculado; caso contrario retorna 422 pedindo para inativar. */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
