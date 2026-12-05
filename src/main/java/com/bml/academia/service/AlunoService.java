package com.bml.academia.service;

import com.bml.academia.dto.AlunoForm;
import com.bml.academia.dto.AlunoResumoDTO;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Locale;

/**
 * Regras de negócio do cadastro de alunos e de suas contas de acesso.
 */
@Service
@Transactional(readOnly = true)
public class AlunoService {

    private final AlunoRepository alunoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final AlunoMapper alunoMapper;
    private final SessoesUsuario sessoesUsuario;

    public AlunoService(AlunoRepository alunoRepository,
                        UsuarioRepository usuarioRepository,
                        PasswordEncoder passwordEncoder,
                        AlunoMapper alunoMapper,
                        SessoesUsuario sessoesUsuario) {
        this.alunoRepository = alunoRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.alunoMapper = alunoMapper;
        this.sessoesUsuario = sessoesUsuario;
    }

    // ------------------------------------------------------------------ consultas

    public Page<AlunoResumoDTO> listar(String termo, Status status, Pageable pageable) {
        String filtro = StringUtils.hasText(termo) ? termo.trim() : null;
        return alunoRepository.buscar(filtro, status, pageable).map(alunoMapper::toResumo);
    }

    public AlunoResumoDTO buscarResumo(Long id) {
        return alunoMapper.toResumo(buscarComUsuario(id));
    }

    public AlunoForm buscarParaEdicao(Long id) {
        return alunoMapper.toForm(buscarComUsuario(id));
    }

    // ------------------------------------------------------------------ comandos

    /**
     * Cadastra o aluno e cria sua conta de acesso (perfil ALUNO, senha em BCrypt).
     *
     * @return id do aluno criado
     */
    @Transactional
    public Long cadastrar(AlunoForm form) {
        String cpf = somenteDigitos(form.getCpf());
        String email = normalizarEmail(form.getEmail());
        String username = form.getUsername().trim();

        validarCpfDisponivel(cpf, null);
        validarEmailDisponivel(email, null);
        validarUsernameDisponivel(username, null);

        Usuario usuario = usuarioRepository.save(
                new Usuario(username, passwordEncoder.encode(form.getSenha()), Perfil.ALUNO));

        Aluno aluno = new Aluno(form.getNome().trim(), cpf, form.getDataNascimento(), email,
                form.getTelefone().trim(), form.getDataMatricula(), usuario);

        return alunoRepository.save(aluno).getId();
    }

    /** Atualiza os dados pessoais e o login. A senha é alterada em operação própria. */
    @Transactional
    public void atualizar(Long id, AlunoForm form) {
        Aluno aluno = buscarComUsuario(id);
        String cpf = somenteDigitos(form.getCpf());
        String email = normalizarEmail(form.getEmail());
        String username = form.getUsername().trim();

        validarCpfDisponivel(cpf, aluno.getId());
        validarEmailDisponivel(email, aluno.getId());
        validarUsernameDisponivel(username, aluno.getUsuario().getId());

        aluno.atualizarDados(form.getNome().trim(), cpf, form.getDataNascimento(), email,
                form.getTelefone().trim(), form.getDataMatricula());
        String usernameAnterior = aluno.getUsuario().getUsername();
        if (!usernameAnterior.equals(username)) {
            aluno.getUsuario().setUsername(username);
            // A sessão aberta ainda carrega o login antigo: o aluno entra de novo com o novo
            sessoesUsuario.encerrar(usernameAnterior);
        }
        // Entidades gerenciadas: o Hibernate grava as alterações no commit (dirty checking)
    }

    @Transactional
    public void ativar(Long id) {
        buscarComUsuario(id).ativar();
    }

    /** Desativa o aluno e bloqueia o login. Os dados e o histórico são mantidos. */
    @Transactional
    public void desativar(Long id) {
        Aluno aluno = buscarComUsuario(id);
        aluno.desativar();
        sessoesUsuario.encerrar(aluno.getUsuario().getUsername());
    }

    /** Redefine a senha e derruba as sessões abertas (quem estava logado precisa da senha nova). */
    @Transactional
    public void redefinirSenha(Long id, String novaSenha) {
        Usuario usuario = buscarComUsuario(id).getUsuario();
        usuario.alterarSenha(passwordEncoder.encode(novaSenha));
        sessoesUsuario.encerrar(usuario.getUsername());
    }

    // ------------------------------------------------------------------ apoio

    private Aluno buscarComUsuario(Long id) {
        return alunoRepository.findComUsuarioById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Aluno não encontrado."));
    }

    /** CPF é opcional: sem CPF não há o que conferir. */
    private void validarCpfDisponivel(String cpf, Long alunoIdIgnorado) {
        if (cpf == null) {
            return;
        }
        boolean emUso = alunoIdIgnorado == null
                ? alunoRepository.existsByCpf(cpf)
                : alunoRepository.existsByCpfAndIdNot(cpf, alunoIdIgnorado);
        if (emUso) {
            throw new RegraNegocioException("cpf", "Já existe um aluno cadastrado com este CPF.");
        }
    }

    private void validarEmailDisponivel(String email, Long alunoIdIgnorado) {
        boolean emUso = alunoIdIgnorado == null
                ? alunoRepository.existsByEmail(email)
                : alunoRepository.existsByEmailAndIdNot(email, alunoIdIgnorado);
        if (emUso) {
            throw new RegraNegocioException("email", "Já existe um aluno cadastrado com este e-mail.");
        }
    }

    private void validarUsernameDisponivel(String username, Long usuarioIdIgnorado) {
        boolean emUso = usuarioIdIgnorado == null
                ? usuarioRepository.existsByUsername(username)
                : usuarioRepository.existsByUsernameAndIdNot(username, usuarioIdIgnorado);
        if (emUso) {
            throw new RegraNegocioException("username", "Este usuário de acesso já está em uso.");
        }
    }

    /** "529.982.247-25" → "52998224725"; em branco → null. */
    private static String somenteDigitos(String valor) {
        if (valor == null) {
            return null;
        }
        String digitos = valor.replaceAll("\\D", "");
        return digitos.isEmpty() ? null : digitos;
    }

    private static String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
