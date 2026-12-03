package com.bml.academia.service;

import com.bml.academia.entity.ExecucaoTreino;
import com.bml.academia.entity.ProgramacaoTreino;
import com.bml.academia.entity.Treino;
import com.bml.academia.repository.ExecucaoTreinoRepository;
import com.bml.academia.repository.ProgramacaoTreinoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Define qual é o treino atual do aluno no rodízio (A → B → C → ... → A).
 * Regras, em ordem:
 * <ol>
 *   <li>Se há um treino em andamento (iniciado e não finalizado) que ainda está na sequência, ele é o atual.</li>
 *   <li>Senão, o atual é o treino seguinte ao último finalizado, voltando ao início depois do último.</li>
 *   <li>Sem histórico (ou se o último finalizado saiu da sequência), o atual é o primeiro da fila.</li>
 *   <li>Treinos inativos são pulados. Sem nenhum treino ativo, não há treino atual.</li>
 * </ol>
 */
@Service
@Transactional(readOnly = true)
public class ProximoTreinoService {

    private final ProgramacaoTreinoRepository programacaoRepository;
    private final ExecucaoTreinoRepository execucaoRepository;

    public ProximoTreinoService(ProgramacaoTreinoRepository programacaoRepository,
                                ExecucaoTreinoRepository execucaoRepository) {
        this.programacaoRepository = programacaoRepository;
        this.execucaoRepository = execucaoRepository;
    }

    public Optional<Treino> treinoAtual(Long alunoId) {
        List<Treino> fila = programacaoRepository.listarPorAluno(alunoId).stream()
                .map(ProgramacaoTreino::getTreino)
                .filter(Treino::isAtivo)
                .toList();
        if (fila.isEmpty()) {
            return Optional.empty();
        }

        // 1. Treino em andamento
        int indiceEmAndamento = execucaoRepository
                .findFirstByAlunoIdAndConcluidaEmIsNullOrderByIniciadaEmDesc(alunoId)
                .map(execucao -> posicaoNaFila(fila, execucao))
                .orElse(-1);
        if (indiceEmAndamento >= 0) {
            return Optional.of(fila.get(indiceEmAndamento));
        }

        // 2 e 3. Seguinte ao último finalizado; sem referência, o primeiro da fila
        int indiceUltimo = execucaoRepository
                .findFirstByAlunoIdAndConcluidaEmIsNotNullOrderByConcluidaEmDesc(alunoId)
                .map(execucao -> posicaoNaFila(fila, execucao))
                .orElse(-1);
        return Optional.of(fila.get((indiceUltimo + 1) % fila.size()));
    }

    /** Posição do treino da sessão na fila, comparando pelo id; -1 se não estiver nela (ou foi removido). */
    private static int posicaoNaFila(List<Treino> fila, ExecucaoTreino execucao) {
        if (execucao.getTreino() == null) {
            return -1;
        }
        Long treinoId = execucao.getTreino().getId();
        for (int i = 0; i < fila.size(); i++) {
            if (fila.get(i).getId().equals(treinoId)) {
                return i;
            }
        }
        return -1;
    }
}
