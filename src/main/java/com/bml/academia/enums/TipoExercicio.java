package com.bml.academia.enums;

/**
 * Natureza do exercício.
 */
public enum TipoExercicio {

    MUSCULACAO("Musculação"),
    PESO_CORPORAL("Peso corporal"),
    CARDIO("Cardio"),
    FUNCIONAL("Funcional"),
    ALONGAMENTO("Alongamento");

    private final String descricao;

    TipoExercicio(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
