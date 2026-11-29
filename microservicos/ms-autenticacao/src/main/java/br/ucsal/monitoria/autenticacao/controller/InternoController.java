package br.ucsal.monitoria.autenticacao.controller;

import br.ucsal.monitoria.autenticacao.dto.InternoDto;
import br.ucsal.monitoria.autenticacao.dto.UsuarioDto;
import br.ucsal.monitoria.autenticacao.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * API interna, chamada pelo ORQUESTRADOR (API Gateway) ao cadastrar/ativar/inativar docentes e discentes.
 * Exige a X-Gateway-Key e nao e roteada pelo Gateway para o front-end.
 */
@RestController
@RequestMapping("/internal/usuarios")
@RequiredArgsConstructor
public class InternoController {

    private final UsuarioService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioDto.Response criarLogin(@Valid @RequestBody InternoDto.CriarLoginRequest req) {
        return service.criarOuAcumularPerfil(req);
    }

    @PatchMapping("/{login}/sincronizar-ativo")
    public UsuarioDto.Response sincronizarAtivo(@PathVariable String login,
                                                @Valid @RequestBody InternoDto.SincronizarAtivoRequest req) {
        return service.sincronizarAtivo(login, req);
    }

    @GetMapping("/{login}")
    public UsuarioDto.Response buscar(@PathVariable String login) {
        return service.buscarPorLogin(login);
    }
}
