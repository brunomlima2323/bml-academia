package com.bml.academia.service;

import com.bml.academia.dto.AlunoForm;
import com.bml.academia.entity.Aluno;
import com.bml.academia.entity.Usuario;
import com.bml.academia.enums.Perfil;
import com.bml.academia.enums.Status;
import com.bml.academia.exception.RecursoNaoEncontradoException;
import com.bml.academia.exception.RegraNegocioException;
import com.bml.academia.mapper.AlunoMapper;
import com.bml.academia.repository.AlunoRepository;
import com.bml.academia.repository.UsuarioRepository;
import com.bml.academia.security.SessoesUsuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testes unitários das regras de negócio de alunos (sem Spring e sem banco).
 */
@ExtendWith(MockitoExtension.class)
class AlunoServiceTest {

    @Mock
    private AlunoRepository alunoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private AlunoService alunoService;

    @BeforeEach
    void setUp() {
        alunoService = new AlunoService(alunoRepository, usuarioRepository, passwordEncoder, new AlunoMapper(),
                new SessoesUsuario(new SessionRegistryImpl()));
    }

    // ------------------------------------------------------------------ cadastro

    @Test
    @DisplayName("Cadastro cria usuário ALUNO com senha criptografada e aluno ativo com dados normalizados")
    void cadastrarCriaUsuarioEAluno() {
        when(passwordEncoder.encode("senha123")).thenReturn("hash-bcrypt");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        when(alunoRepository.save(any(Aluno.class))).thenAnswer(inv -> inv.getArgument(0));

        alunoService.cadastrar(formularioValido());

        ArgumentCaptor<Aluno> captor = ArgumentCaptor.forClass(Aluno.class);
        verify(alunoRepository).save(captor.capture());
        Aluno salvo = captor.getValue();

        assertThat(salvo.getNome()).isEqualTo("João da Silva");
        assertThat(salvo.getCpf()).isEqualTo("52998224725");
        assertThat(salvo.getEmail()).isEqualTo("joao@exemplo.com");
        assertThat(salvo.getStatus()).isEqualTo(Status.ATIVO);
        assertThat(salvo.getUsuario().getUsername()).isEqualTo("joao");
        assertThat(salvo.getUsuario().getPerfil()).isEqualTo(Perfil.ALUNO);
        assertThat(salvo.getUsuario().getSenha()).isEqualTo("hash-bcrypt");
        assertThat(salvo.getUsuario().isAtivo()).isTrue();
    }

    @Test
    @DisplayName("Cadastro sem CPF grava null e não consulta duplicidade")
    void cadastrarSemCpf() {
        when(passwordEncoder.encode("senha123")).thenReturn("hash-bcrypt");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        when(alunoRepository.save(any(Aluno.class))).thenAnswer(inv -> inv.getArgument(0));

        AlunoForm form = formularioValido();
        form.setCpf("   ");
        alunoService.cadastrar(form);

        ArgumentCaptor<Aluno> captor = ArgumentCaptor.forClass(Aluno.class);
        verify(alunoRepository).save(captor.capture());
        assertThat(captor.getValue().getCpf()).isNull();
        verify(alunoRepository, never()).existsByCpf(any());
    }

    @Test
    @DisplayName("Cadastro com CPF já existente é rejeitado no campo cpf")
    void cadastrarCpfDuplicado() {
        when(alunoRepository.existsByCpf("52998224725")).thenReturn(true);

        assertThatThrownBy(() -> alunoService.cadastrar(formularioValido()))
                .isInstanceOf(RegraNegocioException.class)
                .hasFieldOrPropertyWithValue("campo", "cpf");
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("Cadastro com e-mail já existente é rejeitado no campo email")
    void cadastrarEmailDuplicado() {
        when(alunoRepository.existsByEmail("joao@exemplo.com")).thenReturn(true);

        assertThatThrownBy(() -> alunoService.cadastrar(formularioValido()))
                .isInstanceOf(RegraNegocioException.class)
                .hasFieldOrPropertyWithValue("campo", "email");
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("Cadastro com usuário de acesso já existente é rejeitado no campo username")
    void cadastrarUsernameDuplicado() {
        when(usuarioRepository.existsByUsername("joao")).thenReturn(true);

        assertThatThrownBy(() -> alunoService.cadastrar(formularioValido()))
                .isInstanceOf(RegraNegocioException.class)
                .hasFieldOrPropertyWithValue("campo", "username");
        verify(alunoRepository, never()).save(any());
    }

    // ------------------------------------------------------------------ edição

    @Test
    @DisplayName("Atualizar aluno inexistente lança RecursoNaoEncontradoException")
    void atualizarAlunoInexistente() {
        when(alunoRepository.findComUsuarioById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> alunoService.atualizar(99L, formularioValido()))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    @DisplayName("Atualizar valida unicidade ignorando o próprio registro e altera dados e login")
    void atualizarAlteraDadosIgnorandoProprioRegistro() {
        Aluno aluno = alunoExistente();
        when(alunoRepository.findComUsuarioById(1L)).thenReturn(Optional.of(aluno));

        AlunoForm form = formularioValido();
        form.setNome("João Atualizado");
        form.setUsername("joao.novo");

        alunoService.atualizar(1L, form);

        verify(alunoRepository).existsByCpfAndIdNot("52998224725", 1L);
        verify(alunoRepository).existsByEmailAndIdNot("joao@exemplo.com", 1L);
        verify(usuarioRepository).existsByUsernameAndIdNot("joao.novo", 10L);
        assertThat(aluno.getNome()).isEqualTo("João Atualizado");
        assertThat(aluno.getUsuario().getUsername()).isEqualTo("joao.novo");
    }

    // ------------------------------------------------------------------ status e senha

    @Test
    @DisplayName("Desativar aluno também bloqueia o login do usuário")
    void desativarBloqueiaUsuario() {
        Aluno aluno = alunoExistente();
        when(alunoRepository.findComUsuarioById(1L)).thenReturn(Optional.of(aluno));

        alunoService.desativar(1L);

        assertThat(aluno.getStatus()).isEqualTo(Status.INATIVO);
        assertThat(aluno.getUsuario().isAtivo()).isFalse();
    }

    @Test
    @DisplayName("Ativar aluno libera novamente o login")
    void ativarLiberaUsuario() {
        Aluno aluno = alunoExistente();
        aluno.desativar();
        when(alunoRepository.findComUsuarioById(1L)).thenReturn(Optional.of(aluno));

        alunoService.ativar(1L);

        assertThat(aluno.getStatus()).isEqualTo(Status.ATIVO);
        assertThat(aluno.getUsuario().isAtivo()).isTrue();
    }

    @Test
    @DisplayName("Redefinir senha grava o novo hash BCrypt")
    void redefinirSenhaGravaHash() {
        Aluno aluno = alunoExistente();
        when(alunoRepository.findComUsuarioById(1L)).thenReturn(Optional.of(aluno));
        when(passwordEncoder.encode("nova123")).thenReturn("novo-hash");

        alunoService.redefinirSenha(1L, "nova123");

        assertThat(aluno.getUsuario().getSenha()).isEqualTo("novo-hash");
    }

    // ------------------------------------------------------------------ apoio

    private AlunoForm formularioValido() {
        AlunoForm form = new AlunoForm();
        form.setNome("  João da Silva ");
        form.setCpf("529.982.247-25");
        form.setDataNascimento(LocalDate.of(1990, 1, 15));
        form.setEmail(" Joao@Exemplo.com ");
        form.setTelefone("(11) 98888-7777");
        form.setDataMatricula(LocalDate.now());
        form.setUsername("joao");
        form.setSenha("senha123");
        form.setConfirmacaoSenha("senha123");
        return form;
    }

    private Aluno alunoExistente() {
        Usuario usuario = new Usuario("joao", "hash-antigo", Perfil.ALUNO);
        ReflectionTestUtils.setField(usuario, "id", 10L);
        Aluno aluno = new Aluno("João da Silva", "52998224725", LocalDate.of(1990, 1, 15),
                "joao@exemplo.com", "(11) 98888-7777", LocalDate.now(), usuario);
        ReflectionTestUtils.setField(aluno, "id", 1L);
        return aluno;
    }
}
