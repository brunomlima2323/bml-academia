package com.bml.academia.service;

import com.bml.academia.dto.EquipeForm;
import com.bml.academia.dto.MembroEquipeDTO;
import com.bml.academia.entity.Usuario;
import com.bml.academia.enums.Perfil;
import com.bml.academia.exception.RecursoNaoEncontradoException;
import com.bml.academia.exception.RegraNegocioException;
import com.bml.academia.repository.UsuarioRepository;
import com.bml.academia.security.SessoesUsuario;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Cadastro da equipe da academia: administradores e instrutores (tela "Equipe", só ADMIN).
 *
 * Regras:
 * <ul>
 *   <li>O perfil precisa ser ADMIN ou INSTRUTOR (alunos têm cadastro próprio).</li>
 *   <li>O usuário de acesso é único no sistema inteiro (equipe e alunos).</li>
 *   <li>Ninguém desativa a si mesmo nem muda o próprio perfil. Como só um ADMIN ativo chega aqui,
 *       isso garante que sempre reste ao menos um administrador ativo.</li>
 *   <li>Desativar, mudar perfil ou login e redefinir senha encerram as sessões abertas da pessoa.</li>
 * </ul>
 */
@Service
@Transactional(readOnly = true)
public class EquipeService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final SessoesUsuario sessoesUsuario;

    public EquipeService(UsuarioRepository usuarioRepository,
                         PasswordEncoder passwordEncoder,
                         SessoesUsuario sessoesUsuario) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.sessoesUsuario = sessoesUsuario;
    }

    // ------------------------------------------------------------------ consultas

    public List<MembroEquipeDTO> listar(String usernameLogado) {
        return usuarioRepository.listarPorPerfis(Perfil.EQUIPE).stream()
                .map(usuario -> MembroEquipeDTO.de(usuario, usernameLogado))
                .toList();
    }

    public MembroEquipeDTO buscar(Long id, String usernameLogado) {
        return MembroEquipeDTO.de(buscarMembro(id), usernameLogado);
    }

    public EquipeForm buscarParaEdicao(Long id) {
        Usuario usuario = buscarMembro(id);
        EquipeForm form = new EquipeForm();
        form.setId(usuario.getId());
        form.setNome(usuario.getNome());
        form.setUsername(usuario.getUsername());
        form.setPerfil(usuario.getPerfil());
        return form;
    }

    // ------------------------------------------------------------------ comandos

    /** @return id do usuário criado */
    @Transactional
    public Long cadastrar(EquipeForm form) {
        validarPerfil(form.getPerfil());
        String username = form.getUsername().trim();
        if (usuarioRepository.existsByUsername(username)) {
            throw usernameEmUso();
        }
        Usuario usuario = new Usuario(username, passwordEncoder.encode(form.getSenha()), form.getPerfil());
        usuario.setNome(form.getNome().trim());
        return usuarioRepository.save(usuario).getId();
    }

    @Transactional
    public void atualizar(Long id, EquipeForm form, String usernameLogado) {
        validarPerfil(form.getPerfil());
        Usuario usuario = buscarMembro(id);
        String username = form.getUsername().trim();
        if (usuarioRepository.existsByUsernameAndIdNot(username, id)) {
            throw usernameEmUso();
        }
        boolean mudouPerfil = usuario.getPerfil() != form.getPerfil();
        if (mudouPerfil && usuario.getUsername().equals(usernameLogado)) {
            throw new RegraNegocioException("perfil", "Você não pode alterar o seu próprio perfil.");
        }

        String usernameAnterior = usuario.getUsername();
        usuario.setNome(form.getNome().trim());
        usuario.setUsername(username);
        usuario.alterarPerfil(form.getPerfil());

        // A sessão guarda login e perfil do momento da entrada: a pessoa precisa entrar de novo
        if (mudouPerfil || !usernameAnterior.equals(username)) {
            sessoesUsuario.encerrar(usernameAnterior);
        }
    }

    @Transactional
    public void ativar(Long id) {
        buscarMembro(id).ativar();
    }

    @Transactional
    public void desativar(Long id, String usernameLogado) {
        Usuario usuario = buscarMembro(id);
        if (usuario.getUsername().equals(usernameLogado)) {
            throw new RegraNegocioException("Você não pode desativar o seu próprio acesso.");
        }
        usuario.desativar();
        sessoesUsuario.encerrar(usuario.getUsername());
    }

    /** Para a própria senha existe "Alterar minha senha", que confere a senha atual. */
    @Transactional
    public void redefinirSenha(Long id, String novaSenha, String usernameLogado) {
        Usuario usuario = buscarMembro(id);
        if (usuario.getUsername().equals(usernameLogado)) {
            throw new RegraNegocioException("Para a sua própria senha, use \"Alterar minha senha\".");
        }
        usuario.alterarSenha(passwordEncoder.encode(novaSenha));
        sessoesUsuario.encerrar(usuario.getUsername());
    }

    // ------------------------------------------------------------------ apoio

    private Usuario buscarMembro(Long id) {
        return usuarioRepository.findByIdAndPerfilIn(id, Perfil.EQUIPE)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Membro da equipe não encontrado."));
    }

    private static void validarPerfil(Perfil perfil) {
        if (perfil == null || !perfil.isEquipe()) {
            throw new RegraNegocioException("perfil", "Escolha Administrador ou Instrutor.");
        }
    }

    private static RegraNegocioException usernameEmUso() {
        return new RegraNegocioException("username", "Este usuário de acesso já está em uso.");
    }
}
