package com.bml.academia.dto;

import com.bml.academia.enums.Status;

import java.time.LocalDate;

/**
 * Linha da listagem de modelos de treino, montada direto na consulta JPQL (construtor "new").
 *
 * @param quantidadeExercicios quantas séries (exercícios) o modelo possui
 * @param quantidadeAlunos     quantos alunos receberam uma cópia do modelo
 */
public record TreinoResumoDTO(
        Long id,
        String identificador,
        String nome,
        String descricao,
        Status status,
        LocalDate dataCriacao,
        Long quantidadeExercicios,
        Long quantidadeAlunos
) {

    public boolean ativo() {
        return status == Status.ATIVO;
    }
}
