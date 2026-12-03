package com.bml.academia.enums;

/**
 * Perfis de acesso ao sistema.
 * No Spring Security viram as authorities ROLE_ADMIN e ROLE_ALUNO.
 */
public enum Perfil {

    ADMIN("Administrador"),
    ALUNO("Aluno");

    private final String descricao;

    Perfil(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
