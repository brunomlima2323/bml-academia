package com.bml.academia.config;

import com.bml.academia.entity.Usuario;
import com.bml.academia.enums.Perfil;
import com.bml.academia.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testes unitários da criação do administrador: nunca com senha padrão fora do ambiente de desenvolvimento.
 */
@ExtendWith(MockitoExtension.class)
class AdministradorInicializadorTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Test
    @DisplayName("Se o admin já existe, nada muda (a senha configurada é ignorada)")
    void adminExistente() {
        when(usuarioRepository.existsByUsername("admin")).thenReturn(true);

        inicializador("").run();

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("Sem admin e sem senha configurada, a aplicação não sobe")
    void semSenhaConfigurada() {
        when(usuarioRepository.existsByUsername("admin")).thenReturn(false);

        assertThatThrownBy(() -> inicializador("  ").run())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("BML_ADMIN_SENHA_INICIAL");
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("Senha inicial curta demais é recusada")
    void senhaCurta() {
        when(usuarioRepository.existsByUsername("admin")).thenReturn(false);

        assertThatThrownBy(() -> inicializador("1234567").run())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("8 caracteres");
    }

    @Test
    @DisplayName("Cria o admin com a senha configurada, guardada como hash")
    void criaAdmin() {
        when(usuarioRepository.existsByUsername("admin")).thenReturn(false);

        inicializador("S3nha-Forte!").run();

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        Usuario admin = captor.getValue();
        assertThat(admin.getUsername()).isEqualTo("admin");
        assertThat(admin.getPerfil()).isEqualTo(Perfil.ADMIN);
        assertThat(admin.getSenha()).isNotEqualTo("S3nha-Forte!");
        assertThat(passwordEncoder.matches("S3nha-Forte!", admin.getSenha())).isTrue();
    }

    private AdministradorInicializador inicializador(String senha) {
        return new AdministradorInicializador(usuarioRepository, passwordEncoder, senha);
    }
}
