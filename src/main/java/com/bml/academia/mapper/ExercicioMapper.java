package com.bml.academia.mapper;

import com.bml.academia.dto.ExercicioDTO;
import com.bml.academia.dto.ExercicioForm;
import com.bml.academia.entity.Exercicio;
import com.bml.academia.service.ExercicioImagemResolver;
import org.springframework.stereotype.Component;

/**
 * Converte Exercicio nos DTOs das telas.
 * A imagem exibida é sempre decidida pelo {@link ExercicioImagemResolver}.
 */
@Component
public class ExercicioMapper {

    private final ExercicioImagemResolver imagemResolver;

    public ExercicioMapper(ExercicioImagemResolver imagemResolver) {
        this.imagemResolver = imagemResolver;
    }

    public ExercicioDTO toDTO(Exercicio exercicio) {
        return new ExercicioDTO(
                exercicio.getId(),
                exercicio.getNome(),
                exercicio.getDescricao(),
                exercicio.getGrupoMuscular(),
                exercicio.getTipo(),
                imagemResolver.resolver(exercicio.getImagemUrl()),
                imagemResolver.possuiImagem(exercicio.getImagemUrl())
        );
    }

    /** Para edição: mantém o valor ORIGINAL da imagem (vazio continua vazio). */
    public ExercicioForm toForm(Exercicio exercicio) {
        ExercicioForm form = new ExercicioForm();
        form.setId(exercicio.getId());
        form.setNome(exercicio.getNome());
        form.setDescricao(exercicio.getDescricao());
        form.setGrupoMuscular(exercicio.getGrupoMuscular());
        form.setTipo(exercicio.getTipo());
        form.setImagemUrl(exercicio.getImagemUrl());
        return form;
    }
}
