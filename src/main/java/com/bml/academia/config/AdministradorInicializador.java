package com.bml.academia.config;

import com.bml.academia.entity.Usuario;
import com.bml.academia.enums.Perfil;
import com.bml.academia.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Garante que exista o usuário administrador "admin" (em todos os profiles).
 *
 * A senha inicial vem da propriedade {@code bml.admin.senha-inicial}
 * (variável de ambiente {@code BML_ADMIN_SENHA_INICIAL}). No profile "dev" ela já vem preenchida;
 * em produção não há senha padrão: sem a variável, a aplicação não sobe, para nunca nascer
 * com uma senha de administrador conhecida.
 *
 * A senha só é usada na criação. Depois disso, a variável pode ser removida.
 */
@Component
@Order(1)
public class AdministradorInicializador implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdministradorInicializador.class);

    static final String USERNAME_ADMIN = "admin";
    static final int TAMANHO_MINIMO_SENHA = 8;

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final String senhaInicial;

    public AdministradorInicializador(UsuarioRepository usuarioRepository,
                                      PasswordEncoder passwordEncoder,
                                      @Value("${bml.admin.senha-inicial:}") String senhaInicial) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.senhaInicial = senhaInicial;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (usuarioRepository.existsByUsername(USERNAME_ADMIN)) {
            return;
        }
        if (senhaInicial == null || senhaInicial.isBlank()) {
            throw new IllegalStateException("Não existe usuário administrador. Defina a senha inicial dele na "
                    + "variável de ambiente BML_ADMIN_SENHA_INICIAL (mínimo de " + TAMANHO_MINIMO_SENHA
                    + " caracteres) e inicie a aplicação novamente.");
        }
        if (senhaInicial.length() < TAMANHO_MINIMO_SENHA) {
            throw new IllegalStateException("A senha inicial do administrador (BML_ADMIN_SENHA_INICIAL) deve ter "
                    + "pelo menos " + TAMANHO_MINIMO_SENHA + " caracteres.");
        }
        Usuario admin = new Usuario(USERNAME_ADMIN, passwordEncoder.encode(senhaInicial), Perfil.ADMIN);
        admin.setNome("Administrador");
        usuarioRepository.save(admin);
        log.warn("Usuário administrador '{}' criado com a senha inicial configurada.", USERNAME_ADMIN);
    }
}
