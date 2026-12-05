package com.bml.academia.service;

import com.bml.academia.dto.ExercicioDoTreinoDTO;
import com.bml.academia.dto.PainelAlunoDTO;
import com.bml.academia.dto.SequenciaItemDTO;
import com.bml.academia.dto.TreinoDoAlunoDTO;
import com.bml.academia.dto.TreinoFinalizadoDTO;
import com.bml.academia.entity.Aluno;
import com.bml.academia.entity.ExecucaoExercicio;
import com.bml.academia.entity.ExecucaoTreino;
import com.bml.academia.entity.ProgramacaoTreino;
import com.bml.academia.entity.Serie;
import com.bml.academia.entity.Treino;
import com.bml.academia.exception.RecursoNaoEncontradoException;
import com.bml.academia.exception.RegraNegocioException;
import com.bml.academia.mapper.SerieMapper;
import com.bml.academia.repository.AlunoRepository;
import com.bml.academia.repository.ExecucaoExercicioRepository;
import com.bml.academia.repository.ExecucaoTreinoRepository;
import com.bml.academia.repository.ProgramacaoTreinoRepository;
import com.bml.academia.repository.SerieRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Regras da área do aluno: painel, treino atual, consulta dos treinos e marcação de exercícios.
 *
 * O aluno é sempre identificado pelo usuário autenticado (nunca por um id vindo da tela),
 * o que impede que um aluno veja ou marque os treinos de outro.
 *
 * Marcar o primeiro exercício inicia a sessão (ExecucaoTreino em andamento); desmarcar o último
 * a descarta. Finalizar grava a conclusão, o que avança o rodízio para o próximo treino.
 */
@Service
@Transactional(readOnly = true)
public class AreaAlunoService {

    private final AlunoRepository alunoRepository;
    private final ProgramacaoTreinoRepository programacaoRepository;
    private final SerieRepository serieRepository;
    private final ExecucaoTreinoRepository execucaoTreinoRepository;
    private final ExecucaoExercicioRepository execucaoExercicioRepository;
    private final ProximoTreinoService proximoTreinoService;
    private final SerieMapper serieMapper;

    public AreaAlunoService(AlunoRepository alunoRepository,
                            ProgramacaoTreinoRepository programacaoRepository,
                            SerieRepository serieRepository,
                            ExecucaoTreinoRepository execucaoTreinoRepository,
                            ExecucaoExercicioRepository execucaoExercicioRepository,
                            ProximoTreinoService proximoTreinoService,
                            SerieMapper serieMapper) {
        this.alunoRepository = alunoRepository;
        this.programacaoRepository = programacaoRepository;
        this.serieRepository = serieRepository;
        this.execucaoTreinoRepository = execucaoTreinoRepository;
        this.execucaoExercicioRepository = execucaoExercicioRepository;
        this.proximoTreinoService = proximoTreinoService;
        this.serieMapper = serieMapper;
    }

    // ------------------------------------------------------------------ consultas

    public PainelAlunoDTO montarPainel(String username) {
        Aluno aluno = buscarAluno(username);
        Optional<Treino> atual = proximoTreinoService.treinoAtual(aluno.getId());
        Long atualId = atual.map(Treino::getId).orElse(null);

        Map<Long, Long> exerciciosPorTreino = new HashMap<>();
        for (Object[] linha : serieRepository.contarPorTreinoDoAluno(aluno.getId())) {
            exerciciosPorTreino.put((Long) linha[0], (Long) linha[1]);
        }
        List<SequenciaItemDTO> sequencia = new ArrayList<>();
        for (ProgramacaoTreino item : programacaoRepository.listarPorAluno(aluno.getId())) {
            Treino treino = item.getTreino();
            sequencia.add(new SequenciaItemDTO(treino.getId(), sequencia.size() + 1, treino.getIdentificador(),
                    treino.getNome(), treino.isAtivo(), treino.getId().equals(atualId),
                    exerciciosPorTreino.getOrDefault(treino.getId(), 0L).intValue()));
        }

        TreinoDoAlunoDTO treinoAtual = atual.map(treino -> montarTreino(aluno, treino, true)).orElse(null);
        return new PainelAlunoDTO(primeiroNome(aluno.getNome()), treinoAtual, sequencia,
                execucaoTreinoRepository.countByAlunoIdAndConcluidaEmIsNotNull(aluno.getId()));
    }

    /** Treino atual do rodízio, com os exercícios já marcados; vazio se o aluno não tem treino ativo. */
    public Optional<TreinoDoAlunoDTO> treinoAtual(String username) {
        Aluno aluno = buscarAluno(username);
        return proximoTreinoService.treinoAtual(aluno.getId()).map(treino -> montarTreino(aluno, treino, true));
    }

    /** Qualquer treino da sequência do PRÓPRIO aluno, para consulta. Outro id resulta em 404. */
    public TreinoDoAlunoDTO verTreino(String username, Long treinoId) {
        Aluno aluno = buscarAluno(username);
        Treino treino = programacaoRepository.listarPorAluno(aluno.getId()).stream()
                .map(ProgramacaoTreino::getTreino)
                .filter(t -> t.getId().equals(treinoId))
                .findFirst()
                .orElseThrow(() -> new RecursoNaoEncontradoException("Treino não encontrado."));
        boolean atual = proximoTreinoService.treinoAtual(aluno.getId())
                .map(t -> t.getId().equals(treinoId))
                .orElse(false);
        return montarTreino(aluno, treino, atual);
    }

    // ------------------------------------------------------------------ comandos

    /**
     * Marca ou desmarca um exercício do treino atual.
     *
     * @return true se o exercício ficou marcado; false se foi desmarcado
     */
    @Transactional
    public boolean alternarExercicio(String username, Long serieId) {
        Aluno aluno = buscarAluno(username);
        Treino atual = proximoTreinoService.treinoAtual(aluno.getId())
                .orElseThrow(() -> new RegraNegocioException(null, "Você não tem treino programado."));
        Serie serie = serieRepository.findById(serieId)
                .filter(s -> s.getTreino().getId().equals(atual.getId()))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Exercício não encontrado no treino atual."));

        LocalDateTime agora = LocalDateTime.now();
        ExecucaoTreino execucao = sessaoEmAndamento(aluno, atual)
                .orElseGet(() -> execucaoTreinoRepository.save(new ExecucaoTreino(aluno, atual, agora)));

        Optional<ExecucaoExercicio> marcado =
                execucaoExercicioRepository.findByExecucaoIdAndSerieId(execucao.getId(), serieId);
        if (marcado.isEmpty()) {
            execucaoExercicioRepository.save(new ExecucaoExercicio(execucao, serie, agora));
            return true;
        }

        boolean eraOUltimoMarcado = execucaoExercicioRepository.countByExecucaoId(execucao.getId()) == 1;
        execucaoExercicioRepository.delete(marcado.get());
        // Nada mais marcado: o treino volta a "não iniciado" (não fica uma sessão vazia no histórico)
        if (eraOUltimoMarcado) {
            execucaoTreinoRepository.delete(execucao);
        }
        return false;
    }

    /**
     * Finaliza o treino de hoje: grava a conclusão e, com isso, o rodízio avança para o próximo.
     * Exige pelo menos um exercício marcado (sem marcação não existe sessão em andamento).
     */
    @Transactional
    public TreinoFinalizadoDTO finalizarTreino(String username) {
        Aluno aluno = buscarAluno(username);
        Treino atual = proximoTreinoService.treinoAtual(aluno.getId())
                .orElseThrow(() -> new RegraNegocioException(null, "Você não tem treino programado."));
        ExecucaoTreino execucao = sessaoEmAndamento(aluno, atual)
                .orElseThrow(() -> new RegraNegocioException(null,
                        "Marque pelo menos um exercício como feito antes de finalizar o treino."));
        long feitos = execucaoExercicioRepository.countByExecucaoId(execucao.getId());
        if (feitos == 0) {
            throw new RegraNegocioException(null,
                    "Marque pelo menos um exercício como feito antes de finalizar o treino.");
        }

        int total = serieRepository.listarPorTreino(atual.getId()).size();
        execucao.concluir(LocalDateTime.now(), total);
        execucaoTreinoRepository.flush(); // o cálculo do próximo treino precisa enxergar a conclusão

        Optional<Treino> proximo = proximoTreinoService.treinoAtual(aluno.getId());
        return new TreinoFinalizadoDTO(atual.getIdentificador(), atual.getNome(), feitos, total,
                proximo.map(Treino::getIdentificador).orElse(null),
                proximo.map(Treino::getNome).orElse(null));
    }

    // ------------------------------------------------------------------ apoio

    private TreinoDoAlunoDTO montarTreino(Aluno aluno, Treino treino, boolean atual) {
        Optional<ExecucaoTreino> sessao = atual ? sessaoEmAndamento(aluno, treino) : Optional.empty();
        Set<Long> marcadas = sessao
                .map(execucao -> execucaoExercicioRepository.listarSeriesMarcadas(execucao.getId()))
                .orElse(Set.of());

        List<ExercicioDoTreinoDTO> exercicios = serieRepository.listarPorTreino(treino.getId()).stream()
                .map(serie -> new ExercicioDoTreinoDTO(serieMapper.toDTO(serie),
                        serie.getExercicio().getDescricao(), marcadas.contains(serie.getId())))
                .toList();
        return new TreinoDoAlunoDTO(treino.getId(), treino.getIdentificador(), treino.getNome(),
                treino.getDescricao(), atual, sessao.isPresent(), exercicios);
    }

    /** Sessão em andamento do aluno, se for deste treino. */
    private Optional<ExecucaoTreino> sessaoEmAndamento(Aluno aluno, Treino treino) {
        return execucaoTreinoRepository.findFirstByAlunoIdAndConcluidaEmIsNullOrderByIniciadaEmDesc(aluno.getId())
                .filter(execucao -> execucao.getTreino() != null
                        && execucao.getTreino().getId().equals(treino.getId()));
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

    /** "Maria da Silva" → "Maria". */
    private static String primeiroNome(String nome) {
        String limpo = nome.trim();
        int espaco = limpo.indexOf(' ');
        return espaco < 0 ? limpo : limpo.substring(0, espaco);
    }
}
