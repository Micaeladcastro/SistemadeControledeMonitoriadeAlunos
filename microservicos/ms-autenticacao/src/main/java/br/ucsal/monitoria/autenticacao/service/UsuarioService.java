package br.ucsal.monitoria.autenticacao.service;

import br.ucsal.monitoria.autenticacao.dto.InternoDto;
import br.ucsal.monitoria.autenticacao.dto.UsuarioDto;
import br.ucsal.monitoria.autenticacao.exception.NaoEncontradoException;
import br.ucsal.monitoria.autenticacao.exception.RegraNegocioException;
import br.ucsal.monitoria.autenticacao.model.Perfil;
import br.ucsal.monitoria.autenticacao.model.Usuario;
import br.ucsal.monitoria.autenticacao.repository.UsuarioRepository;
import br.ucsal.monitoria.autenticacao.security.UsuarioLogado;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final UsuarioLogado usuarioLogado;

    @Transactional(readOnly = true)
    public List<UsuarioDto.Response> listar() {
        return repository.findAll().stream().map(UsuarioDto.Response::from).toList();
    }

    @Transactional
    public UsuarioDto.Response criar(UsuarioDto.Request req) {
        if (repository.existsByLogin(req.login().trim())) {
            throw new RegraNegocioException("Ja existe um usuario com o login " + req.login());
        }
        Usuario u = new Usuario(req.login().trim(), passwordEncoder.encode(req.senha()), req.nome().trim(), req.perfis());
        return UsuarioDto.Response.from(repository.save(u));
    }

    @Transactional
    public UsuarioDto.Response alterarPerfis(Long id, Set<Perfil> perfis) {
        Usuario u = buscar(id);
        if (u.getLogin().equals(usuarioLogado.usuario().getLogin()) && !perfis.contains(Perfil.ADMINISTRADOR)) {
            throw new RegraNegocioException("Voce nao pode remover o seu proprio perfil de ADMINISTRADOR");
        }
        u.setPerfis(new HashSet<>(perfis));
        return UsuarioDto.Response.from(u);
    }

    @Transactional
    public UsuarioDto.Response alterarAtivo(Long id, boolean ativo) {
        Usuario u = buscar(id);
        if (!ativo && u.getLogin().equals(usuarioLogado.usuario().getLogin())) {
            throw new RegraNegocioException("Voce nao pode inativar o seu proprio usuario");
        }
        u.setAtivo(ativo);
        return UsuarioDto.Response.from(u);
    }

    @Transactional
    public void trocarSenha(String senhaAtual, String novaSenha) {
        Usuario u = repository.findByLogin(usuarioLogado.usuario().getLogin()).orElseThrow();
        if (!passwordEncoder.matches(senhaAtual, u.getSenha())) {
            throw new RegraNegocioException("Senha atual incorreta");
        }
        u.setSenha(passwordEncoder.encode(novaSenha));
    }

    // ===================== API interna (chamada pelo orquestrador) =====================

    /**
     * Cria o login de um docente/discente (login = matricula; senha = senha informada ou a matricula),
     * ou reaproveita o usuario existente acumulando o perfil (ex.: docente que tambem e administrador).
     */
    @Transactional
    public UsuarioDto.Response criarOuAcumularPerfil(InternoDto.CriarLoginRequest req) {
        String login = req.login().trim();
        Usuario u = repository.findByLogin(login).orElseGet(() -> {
            String senha = req.senha() == null || req.senha().isBlank() ? login : req.senha();
            return new Usuario(login, passwordEncoder.encode(senha), req.nome().trim(), Set.of());
        });
        u.getPerfis().add(req.perfil());
        if (req.docenteId() != null) {
            u.setDocenteId(req.docenteId());
        }
        if (req.discenteId() != null) {
            u.setDiscenteId(req.discenteId());
        }
        return UsuarioDto.Response.from(repository.save(u));
    }

    /**
     * Ao inativar um docente/discente, o login tambem e bloqueado, a menos que o usuario
     * acumule outro perfil (ex.: um docente que tambem e administrador).
     */
    @Transactional
    public UsuarioDto.Response sincronizarAtivo(String login, InternoDto.SincronizarAtivoRequest req) {
        Usuario u = repository.findByLogin(login).orElseThrow(() -> new NaoEncontradoException("Usuario", login));
        boolean temOutroPerfil = u.getPerfis().stream().anyMatch(p -> p != req.perfil());
        if (!temOutroPerfil) {
            u.setAtivo(req.ativo());
        }
        return UsuarioDto.Response.from(u);
    }

    @Transactional(readOnly = true)
    public UsuarioDto.Response buscarPorLogin(String login) {
        return repository.findByLogin(login).map(UsuarioDto.Response::from)
                .orElseThrow(() -> new NaoEncontradoException("Usuario", login));
    }

    private Usuario buscar(Long id) {
        return repository.findById(id).orElseThrow(() -> new NaoEncontradoException("Usuario", id));
    }
}
