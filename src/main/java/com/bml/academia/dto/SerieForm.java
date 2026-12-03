package com.bml.academia.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Formulário de um exercício dentro do treino (configuração da série).
 */
public class SerieForm {

    private Long id;

    @NotNull(message = "Selecione o exercício.")
    private Long exercicioId;

    @NotNull(message = "Informe a quantidade de séries.")
    @Min(value = 1, message = "Informe pelo menos 1 série.")
    @Max(value = 20, message = "Informe no máximo 20 séries.")
    private Integer series = 3;

    @NotNull(message = "Informe a quantidade de repetições.")
    @Min(value = 1, message = "Informe pelo menos 1 repetição.")
    @Max(value = 100, message = "Informe no máximo 100 repetições.")
    private Integer repeticoes = 12;

    @DecimalMin(value = "0.0", message = "O peso não pode ser negativo.")
    @DecimalMax(value = "9999.99", message = "Informe um peso de até 9999,99 kg.")
    @Digits(integer = 4, fraction = 2, message = "Use no máximo 2 casas decimais.")
    private BigDecimal pesoSugerido;

    @Min(value = 0, message = "O descanso não pode ser negativo.")
    @Max(value = 900, message = "Informe um descanso de até 900 segundos.")
    private Integer descansoSegundos = 60;

    @Size(max = 500, message = "As observações devem ter no máximo 500 caracteres.")
    private String observacoes;

    public boolean isNovo() {
        return id == null;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getExercicioId() {
        return exercicioId;
    }

    public void setExercicioId(Long exercicioId) {
        this.exercicioId = exercicioId;
    }

    public Integer getSeries() {
        return series;
    }

    public void setSeries(Integer series) {
        this.series = series;
    }

    public Integer getRepeticoes() {
        return repeticoes;
    }

    public void setRepeticoes(Integer repeticoes) {
        this.repeticoes = repeticoes;
    }

    public BigDecimal getPesoSugerido() {
        return pesoSugerido;
    }

    public void setPesoSugerido(BigDecimal pesoSugerido) {
        this.pesoSugerido = pesoSugerido;
    }

    public Integer getDescansoSegundos() {
        return descansoSegundos;
    }

    public void setDescansoSegundos(Integer descansoSegundos) {
        this.descansoSegundos = descansoSegundos;
    }

    public String getObservacoes() {
        return observacoes;
    }

    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }
}
