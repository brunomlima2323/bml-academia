package com.bml.academia.dto;

import com.bml.academia.enums.GrupoMuscular;
import com.bml.academia.enums.TipoExercicio;

/**
 * Exercício para exibição (somente leitura).
 *
 * @param imagemUrl    imagem já resolvida: a cadastrada ou a padrão (nunca nula)
 * @param possuiImagem indica se há demonstração cadastrada (false = usando a padrão)
 */
public record ExercicioDTO(
        Long id,
        String nome,
        String descricao,
        GrupoMuscular grupoMuscular,
        TipoExercicio tipo,
        String imagemUrl,
        boolean possuiImagem
) {
}
