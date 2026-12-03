package com.bml.academia.dto;

import java.util.List;

/**
 * Um treino do aluno com os seus exercícios, para as telas da área do aluno.
 *
 * @param atual       é o treino atual do rodízio (só nele dá para marcar exercícios)
 * @param emAndamento o aluno já começou este treino (marcou algum exercício)
 */
public record TreinoDoAlunoDTO(
        Long treinoId,
        String identificador,
        String nome,
        String descricao,
        boolean atual,
        boolean emAndamento,
        List<ExercicioDoTreinoDTO> exercicios
) {

    public int totalExercicios() {
        return exercicios.size();
    }

    public long concluidos() {
        return exercicios.stream().filter(ExercicioDoTreinoDTO::concluido).count();
    }

    /** 0 a 100, para a barra de progresso. */
    public int percentual() {
        return exercicios.isEmpty() ? 0 : (int) (concluidos() * 100 / exercicios.size());
    }

    public boolean completo() {
        return !exercicios.isEmpty() && concluidos() == exercicios.size();
    }
}
