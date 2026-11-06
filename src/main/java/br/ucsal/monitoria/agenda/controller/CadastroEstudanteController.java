package br.ucsal.monitoria.agenda.controller;

import br.ucsal.monitoria.agenda.dto.CadastroEstudanteDto;
import br.ucsal.monitoria.agenda.service.EstudanteService;
import br.ucsal.monitoria.audit.AuditoriaInterceptor;
import br.ucsal.monitoria.dto.AuthDto;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** RF01: cadastro publico do estudante. O login e feito em POST /api/auth/login com o e-mail no campo "login". */
@RestController
@RequestMapping("/api/auth/cadastro")
@RequiredArgsConstructor
public class CadastroEstudanteController {

    private final EstudanteService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AuthDto.LoginResponse cadastrar(@Valid @RequestBody CadastroEstudanteDto req, HttpServletRequest request) {
        request.setAttribute(AuditoriaInterceptor.ATRIBUTO_LOGIN, EstudanteService.normalizarEmail(req.email()));
        return service.cadastrar(req);
    }
}
