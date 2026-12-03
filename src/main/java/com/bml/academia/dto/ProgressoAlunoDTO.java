package com.bml.academia.dto;

import java.util.List;

/**
 * Números de progresso do aluno.
 *
 * @param totalTreinos     treinos finalizados desde sempre
 * @param treinosNoMes     treinos finalizados no mês corrente
 * @param semanasSeguidas  semanas consecutivas com pelo menos um treino (a semana atual só conta se já tiver treino)
 * @param semanas          frequência das últimas semanas, da mais antiga para a atual
 */
public record ProgressoAlunoDTO(long totalTreinos, long treinosNoMes, int semanasSeguidas, List<SemanaDTO> semanas) {

    public boolean temTreinos() {
        return totalTreinos > 0;
    }
}
