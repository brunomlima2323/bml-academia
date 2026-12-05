package com.bml.academia.dto;

/**
 * Resultado do ajuste de carga feito pelo aluno: em qual treino está o exercício
 * e se ele é o treino de hoje (para voltar direto à tela certa).
 */
public record CargaAjustadaDTO(Long treinoId, boolean treinoAtual) {
}
