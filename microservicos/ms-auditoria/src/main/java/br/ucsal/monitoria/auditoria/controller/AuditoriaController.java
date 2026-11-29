package br.ucsal.monitoria.auditoria.controller;

import br.ucsal.monitoria.auditoria.dto.LogAuditoriaDto;
import br.ucsal.monitoria.auditoria.service.AuditoriaService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
public class AuditoriaController {

    private final AuditoriaService service;

    public AuditoriaController(AuditoriaService service) {
        this.service = service;
    }

    /** Consulta dos logs (somente ADMINISTRADOR): GET /api/auditoria?usuario=&page=&size= */
    @GetMapping("/api/auditoria")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public Page<LogAuditoriaDto.Response> listar(@RequestParam(required = false) String usuario,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "50") int size) {
        return service.listar(usuario, page, size);
    }

    /** API interna: o API Gateway envia um registro por requisicao (protegida pela X-Gateway-Key). */
    @PostMapping("/internal/logs")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void registrar(@Valid @RequestBody LogAuditoriaDto.Request req) {
        service.registrar(req);
    }
}
