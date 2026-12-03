package com.bml.academia.dto;

/**
 * Exercício como o aluno o vê: a prescrição (série), as instruções do exercício
 * e se ele já foi marcado como feito no treino em andamento.
 *
 * @param instrucoes descrição de como executar (pode ser nula)
 */
public record ExercicioDoTreinoDTO(SerieDTO serie, String instrucoes, boolean concluido) {
}
