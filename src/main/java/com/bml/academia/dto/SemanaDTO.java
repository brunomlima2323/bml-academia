package com.bml.academia.dto;

/**
 * Uma barra do gráfico de frequência semanal.
 *
 * @param rotulo     início da semana (segunda-feira), ex.: "30/11"
 * @param quantidade treinos finalizados na semana
 * @param altura     0 a 100, relativo à semana com mais treinos do período
 * @param atual      é a semana corrente
 */
public record SemanaDTO(String rotulo, long quantidade, int altura, boolean atual) {
}
