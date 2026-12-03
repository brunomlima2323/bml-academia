package com.bml.academia.service;

import com.bml.academia.dto.TreinoDTO;
import com.bml.academia.dto.TreinoForm;
import com.bml.academia.dto.TreinoResumoDTO;
import com.bml.academia.entity.Treino;
import com.bml.academia.enums.Status;
import com.bml.academia.exception.RecursoNaoEncontradoException;
import com.bml.academia.exception.RegraNegocioException;
import com.bml.academia.mapper.TreinoMapper;
import com.bml.academia.repository.SerieRepository;
import com.bml.academia.repository.TreinoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.Locale;

/**
 * Regras de negócio dos treinos (cabeçalho: nome, identificação, status).
 * Cadastro e exclusão valem para os MODELOS; a edição vale tanto para modelos quanto
 * para os treinos dos alunos. Os treinos dos alunos nascem e são removidos pelo
 * {@link ProgramacaoTreinoService}; os exercícios são tratados pelo {@link SerieService}.
 */
@Service
@Transactional(readOnly = true)
public class TreinoService {

    private final TreinoRepository treinoRepository;
    private final SerieRepository serieRepository;
    private final TreinoMapper treinoMapper;

    public TreinoService(TreinoRepository treinoRepository,
                         SerieRepository serieRepository,
                         TreinoMapper treinoMapper) {
        this.treinoRepository = treinoRepository;
        this.serieRepository = serieRepository;
        this.treinoMapper = treinoMapper;
    }

    // ------------------------------------------------------------------ consultas

    /** Listagem de modelos (os treinos dos alunos aparecem na tela de cada aluno). */
    public Page<TreinoResumoDTO> listarModelos(String termo, Status status, Pageable pageable) {
        String filtro = StringUtils.hasText(termo) ? termo.trim() : null;
        return treinoRepository.buscarModelos(filtro, status, pageable);
    }

    /** Modelo ou treino de aluno, com o dono e a origem preenchidos. */
    public TreinoDTO buscar(Long id) {
        return treinoMapper.toDTO(treinoRepository.buscarCompleto(id)
                .orElseThrow(TreinoService::naoEncontrado));
    }

    public TreinoForm buscarParaEdicao(Long id) {
        return treinoMapper.toForm(buscarPorId(id));
    }

    // ------------------------------------------------------------------ comandos

    /** Cadastra um modelo. */
    @Transactional
    public Long cadastrar(TreinoForm form) {
        String nome = form.getNome().trim();
        if (treinoRepository.existsByAlunoIsNullAndNomeIgnoreCase(nome)) {
            throw nomeEmUso();
        }

        Treino treino = new Treino(nome, textoOuNulo(form.getDescricao()),
                normalizarIdentificador(form.getIdentificador()), form.getStatus(), LocalDate.now());
        return treinoRepository.save(treino).getId();
    }

    /** Atualiza um modelo ou um treino de aluno; o nome precisa ser único no mesmo grupo. */
    @Transactional
    public void atualizar(Long id, TreinoForm form) {
        Treino treino = buscarPorId(id);
        String nome = form.getNome().trim();
        boolean emUso = treino.isModelo()
                ? treinoRepository.existsByAlunoIsNullAndNomeIgnoreCaseAndIdNot(nome, id)
                : treinoRepository.existsByAlunoIdAndNomeIgnoreCaseAndIdNot(treino.getAluno().getId(), nome, id);
        if (emUso) {
            throw nomeEmUso();
        }

        treino.atualizar(nome, textoOuNulo(form.getDescricao()),
                normalizarIdentificador(form.getIdentificador()), form.getStatus());
    }

    /**
     * Exclui um modelo e as suas séries. Os alunos que já receberam o modelo
     * não são afetados: as cópias deles continuam existindo.
     * Treinos de alunos são removidos pela tela de treinos do aluno.
     */
    @Transactional
    public void excluir(Long id) {
        Treino treino = buscarPorId(id);
        if (!treino.isModelo()) {
            throw new RegraNegocioException(null,
                    "Este é um treino de aluno. Remova-o pela tela de treinos do aluno.");
        }
        // As cópias continuam existindo; só deixam de apontar para o modelo (gravado pelo dirty checking)
        treinoRepository.findByOrigemId(id).forEach(Treino::desvincularOrigem);
        serieRepository.excluirPorTreino(id);
        treinoRepository.delete(treino);
    }

    // ------------------------------------------------------------------ apoio

    private Treino buscarPorId(Long id) {
        return treinoRepository.findById(id).orElseThrow(TreinoService::naoEncontrado);
    }

    private static RecursoNaoEncontradoException naoEncontrado() {
        return new RecursoNaoEncontradoException("Treino não encontrado.");
    }

    private static RegraNegocioException nomeEmUso() {
        return new RegraNegocioException("nome", "Já existe um treino com este nome.");
    }

    /** " b " → "B". */
    private static String normalizarIdentificador(String identificador) {
        return identificador.trim().toUpperCase(Locale.ROOT);
    }

    private static String textoOuNulo(String valor) {
        return StringUtils.hasText(valor) ? valor.trim() : null;
    }
}
