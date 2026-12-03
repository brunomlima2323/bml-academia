package com.bml.academia.dto;

import com.bml.academia.enums.Status;

/**
 * Aluno que recebeu uma cópia de um modelo.
 *
 * @param treinoId id da cópia (o treino personalizado desse aluno)
 */
public record AlunoDoTreinoDTO(Long alunoId, String nome, Status status, Long treinoId) {

    public boolean ativo() {
        return status == Status.ATIVO;
    }
}
