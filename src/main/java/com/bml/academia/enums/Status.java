package com.bml.academia.enums;

/**
 * Situação de cadastros que podem ser ativados/desativados (Aluno, Treino).
 */
public enum Status {

    ATIVO("Ativo"),
    INATIVO("Inativo");

    private final String descricao;

    Status(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
