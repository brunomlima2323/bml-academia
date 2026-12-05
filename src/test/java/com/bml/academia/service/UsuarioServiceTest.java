package com.bml.academia.service;

import com.bml.academia.entity.Usuario;
import com.bml.academia.enums.Perfil;
import com.bml.academia.exception.RegraNegocioException;
import com.bml.academia.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/**
 * Testes unitários de "Alterar minha senha".
 */
@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private UsuarioService service;

    private Usuario usuario;

    @BeforeEach
    void setUp() {
        service = new UsuarioService(usuarioRepository, passwordEncoder);
        usuario = new Usuario("ana", passwordEncoder.encode("senha-antiga"), Perfil.ALUNO);
        when(usuarioRepository.findByUsername("ana")).thenReturn(Optional.of(usuario));
    }

    @Test
    @DisplayName("Com a senha atual correta, grava a nova senha como hash")
    void alteraSenha() {
        service.alterarPropriaSenha("ana", "senha-antiga", "senha-nova");

        assertThat(passwordEncoder.matches("senha-nova", usuario.getSenha())).isTrue();
        assertThat(passwordEncoder.matches("senha-antiga", usuario.getSenha())).isFalse();
    }

    @Test
    @DisplayName("Senha atual incorreta é recusada, com o erro no campo da senha atual")
    void senhaAtualIncorreta() {
        assertThatThrownBy(() -> service.alterarPropriaSenha("ana", "errada", "senha-nova"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("senha atual está incorreta")
                .extracting("campo").isEqualTo("senhaAtual");
        assertThat(passwordEncoder.matches("senha-antiga", usuario.getSenha())).isTrue();
    }

    @Test
    @DisplayName("A nova senha precisa ser diferente da atual")
    void novaIgualAtual() {
        assertThatThrownBy(() -> service.alterarPropriaSenha("ana", "senha-antiga", "senha-antiga"))
                .isInstanceOf(RegraNegocioException.class)
                .extracting("campo").isEqualTo("novaSenha");
    }

    @Test
    @DisplayName("Usuário inativo (sessão ainda aberta) não altera a senha")
    void usuarioInativo() {
        usuario.desativar();

        assertThatThrownBy(() -> service.alterarPropriaSenha("ana", "senha-antiga", "senha-nova"))
                .isInstanceOf(AccessDeniedException.class);
    }
}
