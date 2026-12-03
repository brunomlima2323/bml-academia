package com.bml.academia.dto;

import java.math.BigDecimal;

/**
 * Exercício feito numa sessão, com a prescrição guardada no momento da marcação (não muda se o treino for editado).
 */
public record ExercicioFeitoDTO(String exercicioNome, int series, int repeticoes, BigDecimal pesoSugerido) {

    /** Ex.: "4 × 12". */
    public String seriesTexto() {
        return series + " × " + repeticoes;
    }

    /** Ex.: "22,5 kg" ou "—". */
    public String pesoTexto() {
        if (pesoSugerido == null) {
            return "—";
        }
        return pesoSugerido.stripTrailingZeros().toPlainString().replace('.', ',') + " kg";
    }
}
