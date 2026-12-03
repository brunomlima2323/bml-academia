package com.bml.academia.dto;

/**
 * Modelo de treino e quantos alunos receberam uma cópia dele (montado na consulta JPQL).
 */
public record ModeloUsoDTO(Long id, String identificador, String nome, Long alunos) {
}
