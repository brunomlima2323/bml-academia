package com.bml.academia.mapper;

import com.bml.academia.dto.SerieDTO;
import com.bml.academia.dto.SerieForm;
import com.bml.academia.entity.Exercicio;
import com.bml.academia.entity.Serie;
import com.bml.academia.service.ExercicioImagemResolver;
import org.springframework.stereotype.Component;

/**
 * Converte Serie nos DTOs das telas. A imagem do exercício passa pelo ExercicioImagemResolver.
 */
@Component
public class SerieMapper {

    private final ExercicioImagemResolver imagemResolver;

    public SerieMapper(ExercicioImagemResolver imagemResolver) {
        this.imagemResolver = imagemResolver;
    }

    /** Requer o exercício carregado (consulta com JOIN FETCH s.exercicio). */
    public SerieDTO toDTO(Serie serie) {
        Exercicio exercicio = serie.getExercicio();
        return new SerieDTO(
                serie.getId(),
                serie.getOrdem(),
                exercicio.getId(),
                exercicio.getNome(),
                exercicio.getGrupoMuscular(),
                imagemResolver.resolver(exercicio.getImagemUrl()),
                serie.getSeries(),
                serie.getRepeticoes(),
                serie.getPesoSugerido(),
                serie.getDescansoSegundos(),
                serie.getObservacoes()
        );
    }

    public SerieForm toForm(Serie serie) {
        SerieForm form = new SerieForm();
        form.setId(serie.getId());
        form.setExercicioId(serie.getExercicio().getId());
        form.setSeries(serie.getSeries());
        form.setRepeticoes(serie.getRepeticoes());
        form.setPesoSugerido(serie.getPesoSugerido());
        form.setDescansoSegundos(serie.getDescansoSegundos());
        form.setObservacoes(serie.getObservacoes());
        return form;
    }
}
