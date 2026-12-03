package com.bml.academia.dto;

import com.bml.academia.enums.GrupoMuscular;

/**
 * Exercício como opção de seleção (ex.: ao adicionar um exercício ao treino).
 */
public record ExercicioOpcaoDTO(Long id, String nome, GrupoMuscular grupoMuscular) {

    /** Ex.: "Supino reto (Peito)". */
    public String rotulo() {
        return nome + " (" + grupoMuscular.getDescricao() + ")";
    }
}
