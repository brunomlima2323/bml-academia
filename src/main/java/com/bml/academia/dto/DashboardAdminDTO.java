package com.bml.academia.dto;

import java.util.List;

/**
 * Indicadores do painel do administrador (somente leitura).
 *
 * @param totalAlunosSemTreino quantos alunos ativos estão sem treino (a lista mostra só os primeiros)
 * @param alunosSemTreino      alunos ativos sem nenhum treino na sequência, mais recentes primeiro
 * @param matriculasRecentes   últimos alunos matriculados
 * @param modelosMaisUsados    modelos com mais alunos
 * @param treinosConcluidosHoje   treinos finalizados hoje por todos os alunos
 * @param treinosConcluidos7Dias  treinos finalizados nos últimos 7 dias (hoje incluído)
 */
public record DashboardAdminDTO(
        long alunosAtivos,
        long alunosInativos,
        long exercicios,
        long exerciciosSemImagem,
        long modelosAtivos,
        long totalAlunosSemTreino,
        List<AlunoResumoDTO> alunosSemTreino,
        List<AlunoResumoDTO> matriculasRecentes,
        List<ModeloUsoDTO> modelosMaisUsados,
        long treinosConcluidosHoje,
        long treinosConcluidos7Dias
) {

    /** Há mais alunos sem treino do que os exibidos na lista. */
    public boolean temMaisAlunosSemTreino() {
        return totalAlunosSemTreino > alunosSemTreino.size();
    }
}
