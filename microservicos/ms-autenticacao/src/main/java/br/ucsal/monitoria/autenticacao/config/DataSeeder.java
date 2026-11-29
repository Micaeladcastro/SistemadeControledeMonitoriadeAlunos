package br.ucsal.monitoria.autenticacao.config;

import br.ucsal.monitoria.autenticacao.model.Perfil;
import br.ucsal.monitoria.autenticacao.model.Usuario;
import br.ucsal.monitoria.autenticacao.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/**
 * Cria o administrador inicial (as senhas precisam de BCrypt, por isso nao estao no SQL do Flyway)
 * e, opcionalmente, os logins de demonstracao prof (docente id 1) e aluno (discente id 1).
 * Os cadastros de docente/discente correspondentes ficam nos microservicos ms-docente e ms-discente.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements ApplicationRunner {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.admin-login}")
    private String adminLogin;
    @Value("${app.seed.admin-password}")
    private String adminSenha;
    @Value("${app.seed.demo-users}")
    private boolean demoUsers;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!usuarioRepository.existsByLogin(adminLogin)) {
            usuarioRepository.save(new Usuario(adminLogin, passwordEncoder.encode(adminSenha), "Administrador",
                    Set.of(Perfil.ADMINISTRADOR)));
            log.info("Usuario administrador '{}' criado", adminLogin);
        }
        if (demoUsers && !usuarioRepository.existsByLogin("prof")) {
            Usuario prof = new Usuario("prof", passwordEncoder.encode("prof123"), "Professor Demonstracao",
                    Set.of(Perfil.COLABORADOR));
            prof.setDocenteId(1L);
            usuarioRepository.save(prof);

            Usuario aluno = new Usuario("aluno", passwordEncoder.encode("aluno123"), "Aluno Demonstracao",
                    Set.of(Perfil.USUARIO));
            aluno.setDiscenteId(1L);
            usuarioRepository.save(aluno);
            log.info("Usuarios de demonstracao criados: prof/prof123 (COLABORADOR) e aluno/aluno123 (USUARIO)");
        }
    }
}
