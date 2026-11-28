package br.ucsal.monitoria.relatoriogerencial.controller;

import br.ucsal.monitoria.relatoriogerencial.service.RelatorioGerencialService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/**
 * PDFs gerenciais (mesmas rotas do monolito). O emissor vem dos headers X-Usuario-* que o API Gateway
 * preenche a partir do token. O PDF 11.1 (relatorio final da monitoria) fica no ms-relatorio.
 */
@RestController
@RequestMapping("/api/relatorios")
public class RelatorioGerencialController {

    private final RelatorioGerencialService service;

    public RelatorioGerencialController(RelatorioGerencialService service) {
        this.service = service;
    }

    /** 5.1: estrutura academica (IES, CAs e cursos). */
    @GetMapping("/estrutura-academica")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<byte[]> estruturaAcademica(@RequestHeader(value = "X-Usuario-Nome", required = false) String nome,
                                                     @RequestHeader(value = "X-Usuario-Login", required = false) String login) {
        return pdf("estrutura-academica.pdf", service.estruturaAcademica(emissor(nome, login)));
    }

    /** 5.2: docentes ativos e inativos (filtro opcional ?status=ATIVO|INATIVO). */
    @GetMapping("/docentes")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<byte[]> docentes(@RequestParam(required = false) String status,
                                           @RequestHeader(value = "X-Usuario-Nome", required = false) String nome,
                                           @RequestHeader(value = "X-Usuario-Login", required = false) String login) {
        return pdf("docentes.pdf", service.docentes(status, emissor(nome, login)));
    }

    /** 9.1: monitorias e relatorios do colaborador (docente) logado. */
    @GetMapping("/minhas-monitorias")
    @PreAuthorize("hasRole('COLABORADOR')")
    public ResponseEntity<byte[]> minhasMonitorias(@RequestHeader(value = "X-Docente-Id", required = false) Long docenteId,
                                                   @RequestHeader(value = "X-Usuario-Nome", required = false) String nome,
                                                   @RequestHeader(value = "X-Usuario-Login", required = false) String login) {
        return pdf("minhas-monitorias.pdf", service.monitoriasDoColaborador(docenteId, emissor(nome, login)));
    }

    private static String emissor(String nomeCodificado, String login) {
        String nome = nomeCodificado == null ? "" : URLDecoder.decode(nomeCodificado, StandardCharsets.UTF_8);
        return (nome + (login == null ? "" : " (" + login + ")")).trim();
    }

    private static ResponseEntity<byte[]> pdf(String arquivo, byte[] conteudo) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=" + arquivo)
                .body(conteudo);
    }
}
