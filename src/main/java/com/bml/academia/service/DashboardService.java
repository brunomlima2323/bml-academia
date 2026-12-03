package com.bml.academia.service;

import com.bml.academia.dto.AlunoResumoDTO;
import com.bml.academia.dto.DashboardAdminDTO;
import com.bml.academia.entity.Aluno;
import com.bml.academia.enums.Status;
import com.bml.academia.mapper.AlunoMapper;
import com.bml.academia.repository.AlunoRepository;
import com.bml.academia.repository.ExecucaoTreinoRepository;
import com.bml.academia.repository.ExercicioRepository;
import com.bml.academia.repository.TreinoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Monta os indicadores do painel do administrador.
 * Cada número vem de uma consulta de contagem ou de uma lista curta (sem carregar tabelas inteiras).
 */
@Service
@Transactional(readOnly = true)
public class DashboardService {

    /** Quantos itens cada lista do painel mostra. */
    static final int ITENS_POR_LISTA = 5;

    private final AlunoRepository alunoRepository;
    private final ExercicioRepository exercicioRepository;
    private final TreinoRepository treinoRepository;
    private final ExecucaoTreinoRepository execucaoTreinoRepository;
    private final AlunoMapper alunoMapper;

    public DashboardService(AlunoRepository alunoRepository,
                            ExercicioRepository exercicioRepository,
                            TreinoRepository treinoRepository,
                            ExecucaoTreinoRepository execucaoTreinoRepository,
                            AlunoMapper alunoMapper) {
        this.alunoRepository = alunoRepository;
        this.exercicioRepository = exercicioRepository;
        this.treinoRepository = treinoRepository;
        this.execucaoTreinoRepository = execucaoTreinoRepository;
        this.alunoMapper = alunoMapper;
    }

    public DashboardAdminDTO montarPainel() {
        Pageable primeiros = PageRequest.of(0, ITENS_POR_LISTA);
        Page<Aluno> semTreino = alunoRepository.buscarAtivosSemTreino(primeiros);
        LocalDateTime inicioDeHoje = LocalDate.now().atStartOfDay();
        LocalDateTime inicioDeAmanha = inicioDeHoje.plusDays(1);

        return new DashboardAdminDTO(
                alunoRepository.countByStatus(Status.ATIVO),
                alunoRepository.countByStatus(Status.INATIVO),
                exercicioRepository.count(),
                exercicioRepository.contarSemImagem(),
                treinoRepository.countByAlunoIsNullAndStatus(Status.ATIVO),
                semTreino.getTotalElements(),
                paraResumo(semTreino.getContent()),
                paraResumo(alunoRepository.buscarMatriculasRecentes(primeiros)),
                treinoRepository.buscarModelosMaisUsados(primeiros),
                execucaoTreinoRepository.countByConcluidaEmGreaterThanEqualAndConcluidaEmLessThan(
                        inicioDeHoje, inicioDeAmanha),
                execucaoTreinoRepository.countByConcluidaEmGreaterThanEqualAndConcluidaEmLessThan(
                        inicioDeHoje.minusDays(6), inicioDeAmanha));
    }

    private List<AlunoResumoDTO> paraResumo(List<Aluno> alunos) {
        return alunos.stream().map(alunoMapper::toResumo).toList();
    }
}
