package com.bml.academia.dto;

import java.util.List;

/**
 * Detalhe de um treino finalizado: o resumo e os exercícios feitos.
 */
public record HistoricoDetalheDTO(HistoricoItemDTO resumo, List<ExercicioFeitoDTO> exercicios) {
}
