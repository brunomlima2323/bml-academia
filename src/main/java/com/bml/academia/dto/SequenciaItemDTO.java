package com.bml.academia.dto;

/**
 * Um treino na sequência do aluno, como aparece no painel (A → B → C).
 *
 * @param atual é o treino atual do rodízio
 */
public record SequenciaItemDTO(Long treinoId, int ordem, String identificador, String nome,
                               boolean ativo, boolean atual, int quantidadeExercicios) {
}
