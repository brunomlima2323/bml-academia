package com.bml.academia.dto;

import com.bml.academia.enums.Status;

/**
 * Um treino na sequência do aluno.
 *
 * @param id    id da ProgramacaoTreino (usado nas ações de mover/remover)
 * @param ordem posição na sequência (1 = primeiro)
 */
public record ProgramacaoDTO(
        Long id,
        int ordem,
        Long treinoId,
        String identificador,
        String nome,
        Status status
) {

    public boolean ativo() {
        return status == Status.ATIVO;
    }
}
