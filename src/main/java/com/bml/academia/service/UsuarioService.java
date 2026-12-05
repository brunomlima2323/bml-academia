package com.bml.academia.service;

import com.bml.academia.entity.Usuario;
import com.bml.academia.exception.RecursoNaoEncontradoException;
import com.bml.academia.exception.RegraNegocioException;
import com.bml.academia.repository.UsuarioRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Operações do usuário logado sobre a própria conta.
 * (A redefinição da senha de um aluno pelo administrador fica em {@link AlunoService#redefinirSenha}.)
 */
@Service
@Transactional(readOnly = true)
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Troca a senha do próprio usuário. Exige a senha atual, para que uma sessão esquecida aberta
     * não permita a outra pessoa tomar a conta.
     */
    @Transactional
    public void alterarPropriaSenha(String username, String senhaAtual, String novaSenha) {
        Usuario usuario = usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
        if (!usuario.isAtivo()) {
            throw new AccessDeniedException("Usuário inativo.");
        }
        if (!passwordEncoder.matches(senhaAtual, usuario.getSenha())) {
            throw new RegraNegocioException("senhaAtual", "A senha atual está incorreta.");
        }
        if (passwordEncoder.matches(novaSenha, usuario.getSenha())) {
            throw new RegraNegocioException("novaSenha", "A nova senha deve ser diferente da atual.");
        }
        usuario.alterarSenha(passwordEncoder.encode(novaSenha));
    }
}
