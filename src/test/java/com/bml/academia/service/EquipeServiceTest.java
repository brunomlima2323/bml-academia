package com.bml.academia.service;

import com.bml.academia.dto.EquipeForm;
import com.bml.academia.entity.Usuario;
import com.bml.academia.enums.Perfil;
import com.bml.academia.exception.RecursoNaoEncontradoException;
import com.bml.academia.exception.RegraNegocioException;
import com.bml.academia.repository.UsuarioRepository;
import com.bml.academia.security.SessoesUsuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testes unitários das regras da equipe (administradores e instrutores).
 */
@ExtendWith(MockitoExtension.class)
class EquipeServiceTest {

    private static final String LOGADO = "admin";

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private SessoesUsuario sessoesUsuario;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private EquipeService service;

    @BeforeEach
    void setUp() {
        service = new EquipeService(usuarioRepository, passwordEncoder, sessoesUsuario);
    }

    // ------------------------------------------------------------------ cadastro

    @Test
    @DisplayName("Cadastra instrutor com nome, perfil e senha em BCrypt")
    void cadastraInstrutor() {
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        service.cadastrar(form(" Carla Souza ", " carla ", Perfil.INSTRUTOR, "senha123"));

        ArgumentCaptor<Usuario> salvo = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(salvo.capture());
        assertThat(salvo.getValue().getNome()).isEqualTo("Carla Souza");
        assertThat(salvo.getValue().getUsername()).isEqualTo("carla");
        assertThat(salvo.getValue().getPerfil()).isEqualTo(Perfil.INSTRUTOR);
        assertThat(passwordEncoder.matches("senha123", salvo.getValue().getSenha())).isTrue();
    }

    @Test
    @DisplayName("Admin pode cadastrar outro administrador")
    void cadastraAdministrador() {
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        service.cadastrar(form("Paulo", "paulo", Perfil.ADMIN, "senha123"));

        ArgumentCaptor<Usuario> salvo = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(salvo.capture());
        assertThat(salvo.getValue().getPerfil()).isEqualTo(Perfil.ADMIN);
    }

    @Test
    @DisplayName("Perfil ALUNO é recusado (aluno tem cadastro próprio)")
    void recusaPerfilAluno() {
        assertThatThrownBy(() -> service.cadastrar(form("X", "x123", Perfil.ALUNO, "senha123")))
                .isInstanceOf(RegraNegocioException.class)
                .extracting("campo").isEqualTo("perfil");
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("Usuário de acesso repetido é recusado")
    void usernameRepetido() {
        when(usuarioRepository.existsByUsername("aluno")).thenReturn(true);

        assertThatThrownBy(() -> service.cadastrar(form("X", "aluno", Perfil.INSTRUTOR, "senha123")))
                .isInstanceOf(RegraNegocioException.class)
                .extracting("campo").isEqualTo("username");
    }

    // ------------------------------------------------------------------ edição

    @Test
    @DisplayName("Mudar o perfil de outra pessoa encerra as sessões dela")
    void mudarPerfilEncerraSessoes() {
        Usuario carla = membro("carla", Perfil.INSTRUTOR);
        when(usuarioRepository.findByIdAndPerfilIn(5L, Perfil.EQUIPE)).thenReturn(Optional.of(carla));

        service.atualizar(5L, form("Carla", "carla", Perfil.ADMIN, null), LOGADO);

        assertThat(carla.getPerfil()).isEqualTo(Perfil.ADMIN);
        verify(sessoesUsuario).encerrar("carla");
    }

    @Test
    @DisplayName("Mudar o login encerra as sessões abertas com o login antigo")
    void mudarLoginEncerraSessoes() {
        Usuario carla = membro("carla", Perfil.INSTRUTOR);
        when(usuarioRepository.findByIdAndPerfilIn(5L, Perfil.EQUIPE)).thenReturn(Optional.of(carla));

        service.atualizar(5L, form("Carla", "carla.souza", Perfil.INSTRUTOR, null), LOGADO);

        assertThat(carla.getUsername()).isEqualTo("carla.souza");
        verify(sessoesUsuario).encerrar("carla");
    }

    @Test
    @DisplayName("Só trocar o nome não derruba ninguém")
    void trocarNomeNaoEncerraSessoes() {
        Usuario carla = membro("carla", Perfil.INSTRUTOR);
        when(usuarioRepository.findByIdAndPerfilIn(5L, Perfil.EQUIPE)).thenReturn(Optional.of(carla));

        service.atualizar(5L, form("Carla Souza", "carla", Perfil.INSTRUTOR, null), LOGADO);

        assertThat(carla.getNome()).isEqualTo("Carla Souza");
        verify(sessoesUsuario, never()).encerrar(anyString());
    }

    @Test
    @DisplayName("Ninguém muda o próprio perfil (sempre resta um administrador)")
    void naoMudaProprioPerfil() {
        Usuario admin = membro(LOGADO, Perfil.ADMIN);
        when(usuarioRepository.findByIdAndPerfilIn(1L, Perfil.EQUIPE)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> service.atualizar(1L, form("Adm", LOGADO, Perfil.INSTRUTOR, null), LOGADO))
                .isInstanceOf(RegraNegocioException.class)
                .extracting("campo").isEqualTo("perfil");
        assertThat(admin.getPerfil()).isEqualTo(Perfil.ADMIN);
    }

    @Test
    @DisplayName("Id de aluno não é encontrado nas telas da equipe")
    void alunoNaoEhMembro() {
        when(usuarioRepository.findByIdAndPerfilIn(9L, Perfil.EQUIPE)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscarParaEdicao(9L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    // ------------------------------------------------------------------ status e senha

    @Test
    @DisplayName("Desativar bloqueia o acesso e encerra as sessões")
    void desativa() {
        Usuario carla = membro("carla", Perfil.INSTRUTOR);
        when(usuarioRepository.findByIdAndPerfilIn(5L, Perfil.EQUIPE)).thenReturn(Optional.of(carla));

        service.desativar(5L, LOGADO);

        assertThat(carla.isAtivo()).isFalse();
        verify(sessoesUsuario).encerrar("carla");
    }

    @Test
    @DisplayName("Ninguém desativa o próprio acesso")
    void naoDesativaASiMesmo() {
        Usuario admin = membro(LOGADO, Perfil.ADMIN);
        when(usuarioRepository.findByIdAndPerfilIn(1L, Perfil.EQUIPE)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> service.desativar(1L, LOGADO)).isInstanceOf(RegraNegocioException.class);
        assertThat(admin.isAtivo()).isTrue();
    }

    @Test
    @DisplayName("Redefinir senha grava o hash e encerra as sessões; a própria senha vai por outra tela")
    void redefineSenha() {
        Usuario carla = membro("carla", Perfil.INSTRUTOR);
        when(usuarioRepository.findByIdAndPerfilIn(5L, Perfil.EQUIPE)).thenReturn(Optional.of(carla));
        Usuario admin = membro(LOGADO, Perfil.ADMIN);
        when(usuarioRepository.findByIdAndPerfilIn(1L, Perfil.EQUIPE)).thenReturn(Optional.of(admin));

        service.redefinirSenha(5L, "nova-senha", LOGADO);

        assertThat(passwordEncoder.matches("nova-senha", carla.getSenha())).isTrue();
        verify(sessoesUsuario).encerrar("carla");
        assertThatThrownBy(() -> service.redefinirSenha(1L, "nova-senha", LOGADO))
                .isInstanceOf(RegraNegocioException.class);
    }

    // ------------------------------------------------------------------ apoio

    private Usuario membro(String username, Perfil perfil) {
        Usuario usuario = new Usuario(username, passwordEncoder.encode("antiga"), perfil);
        usuario.setNome(username);
        return usuario;
    }

    private static EquipeForm form(String nome, String username, Perfil perfil, String senha) {
        EquipeForm form = new EquipeForm();
        form.setNome(nome);
        form.setUsername(username);
        form.setPerfil(perfil);
        form.setSenha(senha);
        form.setConfirmacaoSenha(senha);
        return form;
    }
}
