package com.bml.academia.service;

import com.bml.academia.dto.ExercicioFeitoDTO;
import com.bml.academia.dto.HistoricoDetalheDTO;
import com.bml.academia.dto.HistoricoItemDTO;
import com.bml.academia.dto.ProgressoAlunoDTO;
import com.bml.academia.dto.SemanaDTO;
import com.bml.academia.entity.Aluno;
import com.bml.academia.entity.ExecucaoTreino;
import com.bml.academia.exception.RecursoNaoEncontradoException;
import com.bml.academia.repository.AlunoRepository;
import com.bml.academia.repository.ExecucaoExercicioRepository;
import com.bml.academia.repository.ExecucaoTreinoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Histórico de treinos finalizados e números de progresso do aluno.
 * Como na área do aluno, o aluno é sempre o usuário autenticado.
 */
@Service
@Transactional(readOnly = true)
public class ProgressoAlunoService {

    /** Itens por página do histórico. */
    static final int ITENS_POR_PAGINA = 10;

    /** Semanas exibidas no gráfico de frequência. */
    static final int SEMANAS_NO_GRAFICO = 8;

    /** Até onde olhar para trás ao contar semanas seguidas. */
    static final int SEMANAS_ANALISADAS = 52;

    private static final DateTimeFormatter DIA_MES = DateTimeFormatter.ofPattern("dd/MM");

    private final AlunoRepository alunoRepository;
    private final ExecucaoTreinoRepository execucaoTreinoRepository;
    private final ExecucaoExercicioRepository execucaoExercicioRepository;

    public ProgressoAlunoService(AlunoRepository alunoRepository,
                                 ExecucaoTreinoRepository execucaoTreinoRepository,
                                 ExecucaoExercicioRepository execucaoExercicioRepository) {
        this.alunoRepository = alunoRepository;
        this.execucaoTreinoRepository = execucaoTreinoRepository;
        this.execucaoExercicioRepository = execucaoExercicioRepository;
    }

    // ------------------------------------------------------------------ progresso

    public ProgressoAlunoDTO progresso(String username) {
        Aluno aluno = buscarAluno(username);
        LocalDate hoje = LocalDate.now();
        LocalDate inicioJanela = inicioDaSemana(hoje).minusWeeks(SEMANAS_ANALISADAS - 1L);
        List<LocalDateTime> conclusoes =
                execucaoTreinoRepository.listarConclusoesDesde(aluno.getId(), inicioJanela.atStartOfDay());

        return calcular(execucaoTreinoRepository.countByAlunoIdAndConcluidaEmIsNotNull(aluno.getId()),
                conclusoes, hoje);
    }

    /** Cálculo puro (sem banco), separado para ser testado com datas fixas. */
    static ProgressoAlunoDTO calcular(long totalTreinos, List<LocalDateTime> conclusoes, LocalDate hoje) {
        LocalDate semanaAtual = inicioDaSemana(hoje);
        LocalDate inicioDoMes = hoje.withDayOfMonth(1);

        // Treinos por semana: índice 0 = semana atual, 1 = semana passada...
        Map<Long, Long> porSemana = new HashMap<>();
        long noMes = 0;
        for (LocalDateTime quando : conclusoes) {
            LocalDate dia = quando.toLocalDate();
            long semanasAtras = ChronoUnit.WEEKS.between(inicioDaSemana(dia), semanaAtual);
            porSemana.merge(semanasAtras, 1L, Long::sum);
            if (!dia.isBefore(inicioDoMes)) {
                noMes++;
            }
        }

        // Gráfico: da mais antiga para a atual
        long maximo = 1;
        for (long i = 0; i < SEMANAS_NO_GRAFICO; i++) {
            maximo = Math.max(maximo, porSemana.getOrDefault(i, 0L));
        }
        List<SemanaDTO> semanas = new ArrayList<>();
        for (long i = SEMANAS_NO_GRAFICO - 1; i >= 0; i--) {
            long quantidade = porSemana.getOrDefault(i, 0L);
            semanas.add(new SemanaDTO(semanaAtual.minusWeeks(i).format(DIA_MES), quantidade,
                    (int) (quantidade * 100 / maximo), i == 0));
        }

        // Semanas seguidas: a semana atual sem treino ainda não quebra a sequência
        int seguidas = 0;
        long i = porSemana.getOrDefault(0L, 0L) > 0 ? 0 : 1;
        while (i < SEMANAS_ANALISADAS && porSemana.getOrDefault(i, 0L) > 0) {
            seguidas++;
            i++;
        }
        return new ProgressoAlunoDTO(totalTreinos, noMes, seguidas, semanas);
    }

    // ------------------------------------------------------------------ histórico

    /** Treinos finalizados, do mais recente para o mais antigo. */
    public Page<HistoricoItemDTO> historico(String username, int pagina) {
        Aluno aluno = buscarAluno(username);
        Page<ExecucaoTreino> execucoes = execucaoTreinoRepository.findByAlunoIdAndConcluidaEmIsNotNull(aluno.getId(),
                PageRequest.of(Math.max(pagina, 0), ITENS_POR_PAGINA, Sort.by(Sort.Direction.DESC, "concluidaEm")));

        Map<Long, Long> feitos = new HashMap<>();
        if (execucoes.hasContent()) {
            List<Long> ids = execucoes.map(ExecucaoTreino::getId).getContent();
            for (Object[] linha : execucaoExercicioRepository.contarPorExecucao(ids)) {
                feitos.put((Long) linha[0], (Long) linha[1]);
            }
        }
        return execucoes.map(execucao -> paraItem(execucao, feitos.getOrDefault(execucao.getId(), 0L)));
    }

    /** Um treino finalizado do PRÓPRIO aluno. Sessão de outro aluno ou em andamento resulta em 404. */
    public HistoricoDetalheDTO detalhe(String username, Long execucaoId) {
        Aluno aluno = buscarAluno(username);
        ExecucaoTreino execucao = execucaoTreinoRepository.findByIdAndAlunoId(execucaoId, aluno.getId())
                .filter(e -> !e.isEmAndamento())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Treino não encontrado no seu histórico."));

        List<ExercicioFeitoDTO> exercicios = execucaoExercicioRepository.listarPorExecucao(execucaoId).stream()
                .map(x -> new ExercicioFeitoDTO(x.getExercicio().getNome(), x.getSeries(), x.getRepeticoes(),
                        x.getPesoSugerido()))
                .toList();
        return new HistoricoDetalheDTO(paraItem(execucao, exercicios.size()), exercicios);
    }

    // ------------------------------------------------------------------ apoio

    private static HistoricoItemDTO paraItem(ExecucaoTreino execucao, long feitos) {
        return new HistoricoItemDTO(execucao.getId(), execucao.getTreinoIdentificador(), execucao.getTreinoNome(),
                execucao.getIniciadaEm(), execucao.getConcluidaEm(), feitos, execucao.getTotalExercicios());
    }

    private static LocalDate inicioDaSemana(LocalDate dia) {
        return dia.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    /**
     * Aluno do usuário logado. Um aluno desativado perde o acesso na hora, mesmo com a sessão aberta
     * (desativar só impede o PRÓXIMO login).
     */
    private Aluno buscarAluno(String username) {
        Aluno aluno = alunoRepository.findByUsuarioUsername(username)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Aluno não encontrado."));
        if (!aluno.isAtivo()) {
            throw new AccessDeniedException("Aluno inativo.");
        }
        return aluno;
    }
}
