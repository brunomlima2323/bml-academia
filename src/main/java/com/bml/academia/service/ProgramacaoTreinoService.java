package com.bml.academia.service;

import com.bml.academia.dto.AlunoDoTreinoDTO;
import com.bml.academia.dto.ProgramacaoDTO;
import com.bml.academia.dto.TreinoDTO;
import com.bml.academia.entity.Aluno;
import com.bml.academia.entity.ExecucaoExercicio;
import com.bml.academia.entity.ExecucaoTreino;
import com.bml.academia.entity.ProgramacaoTreino;
import com.bml.academia.entity.Treino;
import com.bml.academia.enums.Status;
import com.bml.academia.exception.RecursoNaoEncontradoException;
import com.bml.academia.exception.RegraNegocioException;
import com.bml.academia.mapper.TreinoMapper;
import com.bml.academia.repository.AlunoRepository;
import com.bml.academia.repository.ExecucaoExercicioRepository;
import com.bml.academia.repository.ExecucaoTreinoRepository;
import com.bml.academia.repository.ProgramacaoTreinoRepository;
import com.bml.academia.repository.SerieRepository;
import com.bml.academia.repository.TreinoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Treinos de cada aluno e a ordem em que ele os executa.
 *
 * Associar um modelo cria uma CÓPIA dele (cabeçalho + séries) que pertence ao aluno:
 * a partir daí a cópia pode ser personalizada sem afetar o modelo nem os outros alunos.
 * Remover o treino do aluno apaga essa cópia.
 * (O cálculo do próximo treino do rodízio fica para a Etapa 8.)
 */
@Service
@Transactional(readOnly = true)
public class ProgramacaoTreinoService {

    private final ProgramacaoTreinoRepository programacaoRepository;
    private final AlunoRepository alunoRepository;
    private final TreinoRepository treinoRepository;
    private final SerieRepository serieRepository;
    private final ExecucaoTreinoRepository execucaoTreinoRepository;
    private final ExecucaoExercicioRepository execucaoExercicioRepository;
    private final TreinoMapper treinoMapper;

    public ProgramacaoTreinoService(ProgramacaoTreinoRepository programacaoRepository,
                                    AlunoRepository alunoRepository,
                                    TreinoRepository treinoRepository,
                                    SerieRepository serieRepository,
                                    ExecucaoTreinoRepository execucaoTreinoRepository,
                                    ExecucaoExercicioRepository execucaoExercicioRepository,
                                    TreinoMapper treinoMapper) {
        this.programacaoRepository = programacaoRepository;
        this.alunoRepository = alunoRepository;
        this.treinoRepository = treinoRepository;
        this.serieRepository = serieRepository;
        this.execucaoTreinoRepository = execucaoTreinoRepository;
        this.execucaoExercicioRepository = execucaoExercicioRepository;
        this.treinoMapper = treinoMapper;
    }

    // ------------------------------------------------------------------ consultas

    /** Sequência de treinos do aluno (1º, 2º, 3º...). */
    public List<ProgramacaoDTO> listarPorAluno(Long alunoId) {
        return programacaoRepository.listarPorAluno(alunoId).stream()
                .map(treinoMapper::toProgramacaoDTO)
                .toList();
    }

    /** Alunos que receberam uma cópia do modelo. */
    public List<AlunoDoTreinoDTO> listarAlunosDoModelo(Long modeloId) {
        return treinoRepository.listarCopias(modeloId).stream()
                .map(treinoMapper::toAlunoDoTreinoDTO)
                .toList();
    }

    /** Modelos ativos que o aluno ainda não possui (nenhum treino dele com o mesmo nome). */
    public List<TreinoDTO> listarModelosDisponiveis(Long alunoId) {
        Set<String> nomesAtuais = programacaoRepository.listarPorAluno(alunoId).stream()
                .map(programacao -> chaveNome(programacao.getTreino().getNome()))
                .collect(Collectors.toSet());
        return treinoRepository.findByAlunoIsNullAndStatusOrderByIdentificadorAscNomeAsc(Status.ATIVO).stream()
                .filter(modelo -> !nomesAtuais.contains(chaveNome(modelo.getNome())))
                .map(treinoMapper::toDTO)
                .toList();
    }

    // ------------------------------------------------------------------ comandos

    /**
     * Entrega o modelo ao aluno: copia o treino e as séries e coloca a cópia na sequência.
     * A posição inicial segue o identificador (ao adicionar o "B" a [A, C], ele entra entre os dois);
     * depois o admin pode reordenar.
     *
     * @return id do treino criado para o aluno
     */
    @Transactional
    public Long associar(Long alunoId, Long modeloId) {
        Aluno aluno = alunoRepository.findById(alunoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Aluno não encontrado."));
        if (modeloId == null) {
            throw new RegraNegocioException(null, "Selecione um treino.");
        }
        Treino modelo = treinoRepository.findById(modeloId)
                .filter(Treino::isModelo)
                .orElseThrow(() -> new RegraNegocioException(null, "Treino não encontrado."));
        if (!modelo.isAtivo()) {
            throw new RegraNegocioException(null, "Somente treinos ativos podem ser associados.");
        }
        if (treinoRepository.existsByAlunoIdAndNomeIgnoreCase(alunoId, modelo.getNome())) {
            throw new RegraNegocioException(null, "O aluno já possui um treino com este nome.");
        }

        Treino copia = treinoRepository.save(modelo.copiarPara(aluno, LocalDate.now()));
        serieRepository.saveAll(serieRepository.listarPorTreino(modeloId).stream()
                .map(serie -> serie.copiarPara(copia))
                .toList());

        List<ProgramacaoTreino> sequencia = new ArrayList<>(programacaoRepository.listarPorAluno(alunoId));
        int posicao = posicaoPorIdentificador(sequencia, copia.getIdentificador());
        ProgramacaoTreino nova = new ProgramacaoTreino(aluno, copia, posicao + 1);
        sequencia.add(posicao, nova);
        Ordenacao.renumerar(sequencia);
        programacaoRepository.save(nova);
        return copia.getId();
    }

    /** Tira o treino da sequência e apaga a cópia do aluno (com as séries personalizadas). */
    @Transactional
    public void remover(Long alunoId, Long programacaoId) {
        List<ProgramacaoTreino> sequencia = new ArrayList<>(programacaoRepository.listarPorAluno(alunoId));
        ProgramacaoTreino alvo = sequencia.get(indiceDe(sequencia, programacaoId));
        Treino treino = alvo.getTreino();

        sequencia.remove(alvo);
        programacaoRepository.delete(alvo);
        Ordenacao.renumerar(sequencia);

        // Proteção: um modelo nunca é apagado por aqui (só a cópia que pertence ao aluno)
        if (!treino.isModelo()) {
            // O histórico de execuções continua (com os nomes e a foto da prescrição), só perde o vínculo
            execucaoTreinoRepository.findByTreinoId(treino.getId()).forEach(ExecucaoTreino::desvincularTreino);
            execucaoExercicioRepository.findBySerieTreinoId(treino.getId()).forEach(ExecucaoExercicio::desvincularSerie);
            // Exclusão pelas entidades (e não em lote) para o Hibernate gravar os desvínculos antes
            serieRepository.deleteAll(serieRepository.listarPorTreino(treino.getId()));
            treinoRepository.delete(treino);
        }
    }

    /** Move o treino uma posição para cima (-1) ou para baixo (+1) na sequência. */
    @Transactional
    public void mover(Long alunoId, Long programacaoId, int deslocamento) {
        List<ProgramacaoTreino> sequencia = new ArrayList<>(programacaoRepository.listarPorAluno(alunoId));
        Ordenacao.mover(sequencia, indiceDe(sequencia, programacaoId), deslocamento);
    }

    // ------------------------------------------------------------------ apoio

    /** Primeira posição cujo identificador é "maior" que o novo; se não houver, o fim da lista. */
    private static int posicaoPorIdentificador(List<ProgramacaoTreino> sequencia, String identificador) {
        for (int i = 0; i < sequencia.size(); i++) {
            if (sequencia.get(i).getTreino().getIdentificador().compareTo(identificador) > 0) {
                return i;
            }
        }
        return sequencia.size();
    }

    /** A busca é feita na lista do PRÓPRIO aluno: um id de outro aluno resulta em 404. */
    private static int indiceDe(List<ProgramacaoTreino> sequencia, Long programacaoId) {
        for (int i = 0; i < sequencia.size(); i++) {
            if (sequencia.get(i).getId().equals(programacaoId)) {
                return i;
            }
        }
        throw new RecursoNaoEncontradoException("Treino do aluno não encontrado.");
    }

    private static String chaveNome(String nome) {
        return nome.trim().toLowerCase(Locale.ROOT);
    }
}
