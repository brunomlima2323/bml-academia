package com.bml.academia.service;

import com.bml.academia.dto.ExercicioDTO;
import com.bml.academia.dto.ExercicioForm;
import com.bml.academia.dto.ExercicioOpcaoDTO;
import com.bml.academia.entity.Exercicio;
import com.bml.academia.enums.GrupoMuscular;
import com.bml.academia.exception.RecursoNaoEncontradoException;
import com.bml.academia.exception.RegraNegocioException;
import com.bml.academia.mapper.ExercicioMapper;
import com.bml.academia.repository.ExecucaoExercicioRepository;
import com.bml.academia.repository.ExercicioRepository;
import com.bml.academia.repository.SerieRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * Regras de negócio do catálogo de exercícios.
 */
@Service
@Transactional(readOnly = true)
public class ExercicioService {

    private final ExercicioRepository exercicioRepository;
    private final SerieRepository serieRepository;
    private final ExecucaoExercicioRepository execucaoExercicioRepository;
    private final ExercicioMapper exercicioMapper;

    public ExercicioService(ExercicioRepository exercicioRepository,
                            SerieRepository serieRepository,
                            ExecucaoExercicioRepository execucaoExercicioRepository,
                            ExercicioMapper exercicioMapper) {
        this.exercicioRepository = exercicioRepository;
        this.serieRepository = serieRepository;
        this.execucaoExercicioRepository = execucaoExercicioRepository;
        this.exercicioMapper = exercicioMapper;
    }

    // ------------------------------------------------------------------ consultas

    public Page<ExercicioDTO> listar(String termo, GrupoMuscular grupo, Pageable pageable) {
        String filtro = StringUtils.hasText(termo) ? termo.trim() : null;
        return exercicioRepository.buscar(filtro, grupo, pageable).map(exercicioMapper::toDTO);
    }

    public ExercicioForm buscarParaEdicao(Long id) {
        return exercicioMapper.toForm(buscarPorId(id));
    }

    /** Todos os exercícios em ordem alfabética, para seleção (ex.: montar um treino). */
    public List<ExercicioOpcaoDTO> listarOpcoes() {
        return exercicioRepository.findAll(Sort.by("nome")).stream()
                .map(e -> new ExercicioOpcaoDTO(e.getId(), e.getNome(), e.getGrupoMuscular()))
                .toList();
    }

    // ------------------------------------------------------------------ comandos

    @Transactional
    public Long cadastrar(ExercicioForm form) {
        String nome = form.getNome().trim();
        validarNomeDisponivel(nome, null);

        Exercicio exercicio = new Exercicio(nome, textoOuNulo(form.getDescricao()),
                form.getGrupoMuscular(), form.getTipo(), textoOuNulo(form.getImagemUrl()));
        return exercicioRepository.save(exercicio).getId();
    }

    @Transactional
    public void atualizar(Long id, ExercicioForm form) {
        Exercicio exercicio = buscarPorId(id);
        String nome = form.getNome().trim();
        validarNomeDisponivel(nome, id);

        exercicio.atualizar(nome, textoOuNulo(form.getDescricao()),
                form.getGrupoMuscular(), form.getTipo(), textoOuNulo(form.getImagemUrl()));
    }

    /**
     * Exclui o exercício. Bloqueado enquanto ele fizer parte de algum treino (Serie)
     * ou aparecer no histórico de execução de algum aluno.
     */
    @Transactional
    public void excluir(Long id) {
        Exercicio exercicio = buscarPorId(id);
        if (serieRepository.existsByExercicioId(id)) {
            throw new RegraNegocioException(null,
                    "O exercício \"" + exercicio.getNome() + "\" faz parte de algum treino. "
                            + "Remova-o dos treinos antes de excluir.");
        }
        if (execucaoExercicioRepository.existsByExercicioId(id)) {
            throw new RegraNegocioException(null,
                    "O exercício \"" + exercicio.getNome() + "\" já aparece no histórico de treinos dos alunos "
                            + "e não pode ser excluído.");
        }
        exercicioRepository.delete(exercicio);
    }

    // ------------------------------------------------------------------ apoio

    private Exercicio buscarPorId(Long id) {
        return exercicioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Exercício não encontrado."));
    }

    private void validarNomeDisponivel(String nome, Long idIgnorado) {
        boolean emUso = idIgnorado == null
                ? exercicioRepository.existsByNomeIgnoreCase(nome)
                : exercicioRepository.existsByNomeIgnoreCaseAndIdNot(nome, idIgnorado);
        if (emUso) {
            throw new RegraNegocioException("nome", "Já existe um exercício com este nome.");
        }
    }

    private static String textoOuNulo(String valor) {
        return StringUtils.hasText(valor) ? valor.trim() : null;
    }
}
