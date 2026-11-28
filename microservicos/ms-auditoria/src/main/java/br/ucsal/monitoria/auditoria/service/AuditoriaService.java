package br.ucsal.monitoria.auditoria.service;

import br.ucsal.monitoria.auditoria.dto.LogAuditoriaDto;
import br.ucsal.monitoria.auditoria.model.LogAuditoria;
import br.ucsal.monitoria.auditoria.repository.LogAuditoriaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditoriaService {

    private final LogAuditoriaRepository repository;

    public AuditoriaService(LogAuditoriaRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void registrar(LogAuditoriaDto.Request req) {
        LogAuditoria log = new LogAuditoria();
        log.setUsuarioLogin(req.usuarioLogin());
        log.setMetodo(req.metodo());
        log.setUri(req.uri().length() > 500 ? req.uri().substring(0, 500) : req.uri());
        log.setAcao(req.acao());
        log.setStatusHttp(req.statusHttp());
        log.setIp(req.ip());
        repository.save(log);
    }

    /** Logs paginados, do mais recente para o mais antigo. Filtro opcional por usuario. */
    @Transactional(readOnly = true)
    public Page<LogAuditoriaDto.Response> listar(String usuario, int page, int size) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 200),
                Sort.by(Sort.Direction.DESC, "dataHora"));
        var pagina = usuario == null || usuario.isBlank() ? repository.findAll(pageable)
                : repository.findByUsuarioLoginContainingIgnoreCase(usuario.trim(), pageable);
        return pagina.map(LogAuditoriaDto.Response::from);
    }
}
