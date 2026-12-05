package com.bml.academia.dto;

import com.bml.academia.entity.Usuario;
import com.bml.academia.enums.Perfil;

/**
 * Linha da listagem da equipe (administradores e instrutores).
 *
 * @param voce true quando o registro é o próprio usuário logado (a tela esconde ações sobre si mesmo)
 */
public record MembroEquipeDTO(Long id, String nome, String username, Perfil perfil, boolean ativo, boolean voce) {

    public static MembroEquipeDTO de(Usuario usuario, String usernameLogado) {
        return new MembroEquipeDTO(usuario.getId(), usuario.getNomeExibicao(), usuario.getUsername(),
                usuario.getPerfil(), usuario.isAtivo(), usuario.getUsername().equals(usernameLogado));
    }
}
