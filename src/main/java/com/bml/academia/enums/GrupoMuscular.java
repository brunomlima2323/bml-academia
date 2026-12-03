package com.bml.academia.enums;

/**
 * Grupo muscular trabalhado principalmente pelo exercício.
 */
public enum GrupoMuscular {

    PEITO("Peito"),
    COSTAS("Costas"),
    OMBROS("Ombros"),
    BICEPS("Bíceps"),
    TRICEPS("Tríceps"),
    PERNAS("Pernas"),
    GLUTEOS("Glúteos"),
    PANTURRILHA("Panturrilha"),
    ABDOMEN("Abdômen"),
    CORPO_INTEIRO("Corpo inteiro");

    private final String descricao;

    GrupoMuscular(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
