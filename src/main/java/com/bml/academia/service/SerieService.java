package com.bml.academia.service;

import com.bml.academia.dto.SerieDTO;
import com.bml.academia.dto.SerieForm;
import com.bml.academia.entity.Exercicio;
import com.bml.academia.entity.Serie;
import com.bml.academia.entity.Treino;
import com.bml.academia.exception.RecursoNaoEncontradoException;
import com.bml.academia.exception.RegraNegocioException;
import com.bml.academia.mapper.SerieMapper;
import com.bml.academia.entity.ExecucaoExercicio;
import com.bml.academia.repository.ExecucaoExercicioRepository;
import com.bml.academia.repository.ExercicioRepository;
import com.bml.academia.repository.SerieRepository;
import com.bml.academia.repository.TreinoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Exercícios dentro de um treino: adicionar, editar, remover e reordenar.
 * Toda operação recebe o id do treino e confere que a série pertence a ele.
 */
@Service
@Transactional(readOnly = true)
public class SerieService {

    private final SerieRepository serieRepository;
    private final TreinoRepository treinoRepository;
    private final ExercicioRepository exercicioRepository;
    private final ExecucaoExercicioRepository execucaoExercicioRepository;
    private final SerieMapper serieMapper;

    public SerieService(SerieRepository serieRepository,
                        TreinoRepository treinoRepository,
                        ExercicioRepository exercicioRepository,
                        ExecucaoExercicioRepository execucaoExercicioRepository,
                        SerieMapper serieMapper) {
        this.serieRepository = serieRepository;
        this.treinoRepository = treinoRepository;
        this.exercicioRepository = exercicioRepository;
        this.execucaoExercicioRepository = execucaoExercicioRepository;
        this.serieMapper = serieMapper;
    }

    // ------------------------------------------------------------------ consultas

    public List<SerieDTO> listarPorTreino(Long treinoId) {
        return serieRepository.listarPorTreino(treinoId).stream()
                .map(serieMapper::toDTO)
                .toList();
    }

    public SerieForm buscarParaEdicao(Long treinoId, Long serieId) {
        return serieMapper.toForm(buscarSerie(treinoId, serieId));
    }

    // ------------------------------------------------------------------ comandos

    /** Adiciona o exercício ao final do treino. */
    @Transactional
    public void adicionar(Long treinoId, SerieForm form) {
        Treino treino = treinoRepository.findById(treinoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Treino não encontrado."));
        Exercicio exercicio = buscarExercicio(form.getExercicioId());
        if (serieRepository.existsByTreinoIdAndExercicioId(treinoId, exercicio.getId())) {
            throw exercicioRepetido();
        }

        int ordem = serieRepository.maiorOrdem(treinoId) + 1;
        serieRepository.save(new Serie(treino, exercicio, form.getSeries(), form.getRepeticoes(),
                form.getPesoSugerido(), form.getDescansoSegundos(), textoOuNulo(form.getObservacoes()), ordem));
    }

    @Transactional
    public void atualizar(Long treinoId, Long serieId, SerieForm form) {
        Serie serie = buscarSerie(treinoId, serieId);
        Exercicio exercicio = buscarExercicio(form.getExercicioId());
        if (serieRepository.existsByTreinoIdAndExercicioIdAndIdNot(treinoId, exercicio.getId(), serieId)) {
            throw exercicioRepetido();
        }

        serie.atualizar(exercicio, form.getSeries(), form.getRepeticoes(), form.getPesoSugerido(),
                form.getDescansoSegundos(), textoOuNulo(form.getObservacoes()));
    }

    /**
     * Remove o exercício do treino e fecha o buraco na numeração.
     * O histórico de quem já fez o exercício é mantido (a foto da prescrição continua; só perde o vínculo).
     */
    @Transactional
    public void remover(Long treinoId, Long serieId) {
        List<Serie> series = new ArrayList<>(serieRepository.listarPorTreino(treinoId));
        Serie alvo = series.get(indiceDe(series, serieId));
        execucaoExercicioRepository.findBySerieId(serieId).forEach(ExecucaoExercicio::desvincularSerie);
        series.remove(alvo);
        serieRepository.delete(alvo);
        Ordenacao.renumerar(series);
    }

    /** Move o exercício uma posição para cima (-1) ou para baixo (+1). */
    @Transactional
    public void mover(Long treinoId, Long serieId, int deslocamento) {
        List<Serie> series = new ArrayList<>(serieRepository.listarPorTreino(treinoId));
        Ordenacao.mover(series, indiceDe(series, serieId), deslocamento);
    }

    // ------------------------------------------------------------------ apoio

    private Serie buscarSerie(Long treinoId, Long serieId) {
        return serieRepository.findById(serieId)
                .filter(serie -> serie.getTreino().getId().equals(treinoId))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Exercício do treino não encontrado."));
    }

    private static int indiceDe(List<Serie> series, Long serieId) {
        for (int i = 0; i < series.size(); i++) {
            if (series.get(i).getId().equals(serieId)) {
                return i;
            }
        }
        throw new RecursoNaoEncontradoException("Exercício do treino não encontrado.");
    }

    private Exercicio buscarExercicio(Long exercicioId) {
        return exercicioRepository.findById(exercicioId)
                .orElseThrow(() -> new RegraNegocioException("exercicioId", "Exercício não encontrado."));
    }

    private static RegraNegocioException exercicioRepetido() {
        return new RegraNegocioException("exercicioId", "Este exercício já está no treino.");
    }

    private static String textoOuNulo(String valor) {
        return StringUtils.hasText(valor) ? valor.trim() : null;
    }
}
