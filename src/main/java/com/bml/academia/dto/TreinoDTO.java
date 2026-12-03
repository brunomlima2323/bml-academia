package com.bml.academia.dto;

import com.bml.academia.enums.Status;

import java.time.LocalDate;

/**
 * Dados do treino para exibição (somente leitura).
 *
 * @param alunoId    dono do treino; nulo quando é um modelo
 * @param alunoNome  nome do dono; nulo quando é um modelo
 * @param origemId   modelo de onde o treino do aluno foi copiado (nulo em modelos ou se o modelo foi excluído)
 * @param origemNome nome desse modelo
 */
public record TreinoDTO(
        Long id,
        String identificador,
        String nome,
        String descricao,
        Status status,
        LocalDate dataCriacao,
        Long alunoId,
        String alunoNome,
        Long origemId,
        String origemNome
) {

    public boolean ativo() {
        return status == Status.ATIVO;
    }

    public boolean modelo() {
        return alunoId == null;
    }

    /** Ex.: "Treino A — Peito e Tríceps". */
    public String titulo() {
        return "Treino " + identificador + " — " + nome;
    }
}
