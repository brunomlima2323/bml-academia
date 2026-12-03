package com.bml.academia.dto;

import com.bml.academia.enums.Status;

import java.time.LocalDate;

/**
 * Dados do aluno para exibição em listagens e cabeçalhos de página (somente leitura).
 * Não contém senha nem qualquer dado sensível do usuário além do login.
 */
public record AlunoResumoDTO(
        Long id,
        String nome,
        String cpfFormatado,
        String email,
        String telefone,
        LocalDate dataMatricula,
        Status status,
        String username
) {

    public boolean ativo() {
        return status == Status.ATIVO;
    }
}
