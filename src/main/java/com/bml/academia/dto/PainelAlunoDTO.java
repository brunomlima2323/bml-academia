package com.bml.academia.dto;

import java.util.List;

/**
 * Dados do painel do aluno.
 *
 * @param primeiroNome  para a saudação ("Olá, Maria")
 * @param treinoAtual   treino atual do rodízio; nulo se o aluno não tem treino ativo
 * @param sequencia     todos os treinos do aluno, na ordem do rodízio
 * @param treinosFinalizados quantos treinos o aluno já finalizou (atalho para o progresso)
 */
public record PainelAlunoDTO(String primeiroNome, TreinoDoAlunoDTO treinoAtual, List<SequenciaItemDTO> sequencia,
                             long treinosFinalizados) {

    public boolean temTreino() {
        return treinoAtual != null;
    }
}
