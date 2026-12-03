package com.bml.academia.dto;

import com.bml.academia.enums.GrupoMuscular;

import java.math.BigDecimal;

/**
 * Exercício do treino com a sua configuração, pronto para exibição.
 *
 * @param imagemUrl imagem do exercício já resolvida (cadastrada ou padrão)
 */
public record SerieDTO(
        Long id,
        int ordem,
        Long exercicioId,
        String exercicioNome,
        GrupoMuscular grupoMuscular,
        String imagemUrl,
        int series,
        int repeticoes,
        BigDecimal pesoSugerido,
        Integer descansoSegundos,
        String observacoes
) {

    /** Ex.: "20 kg", "22,5 kg" ou "—" quando não há peso. */
    public String pesoTexto() {
        if (pesoSugerido == null) {
            return "—";
        }
        return pesoSugerido.stripTrailingZeros().toPlainString().replace('.', ',') + " kg";
    }

    /** Ex.: "60 s" ou "—". */
    public String descansoTexto() {
        return descansoSegundos == null ? "—" : descansoSegundos + " s";
    }

    /** Ex.: "4 × 12". */
    public String seriesTexto() {
        return series + " × " + repeticoes;
    }
}
