package com.bml.academia.dto;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Um treino finalizado, como aparece no histórico do aluno.
 *
 * @param total quantos exercícios o treino tinha ao ser finalizado (pode ser nulo em registros antigos)
 */
public record HistoricoItemDTO(Long id, String identificador, String nome,
                               LocalDateTime iniciadaEm, LocalDateTime concluidaEm,
                               long feitos, Integer total) {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    /** Ex.: "02/12/2026". */
    public String dataTexto() {
        return concluidaEm.format(DATA);
    }

    /** Ex.: "18:45". */
    public String horaTexto() {
        return concluidaEm.format(HORA);
    }

    /** Do primeiro exercício marcado até a finalização. Ex.: "52 min", "1 h 05 min", "< 1 min". */
    public String duracaoTexto() {
        long minutos = Duration.between(iniciadaEm, concluidaEm).toMinutes();
        if (minutos < 1) {
            return "< 1 min";
        }
        if (minutos < 60) {
            return minutos + " min";
        }
        return String.format("%d h %02d min", minutos / 60, minutos % 60);
    }

    /** Ex.: "4 de 5 exercícios" ou "4 exercícios" quando o total não foi registrado. */
    public String resumoTexto() {
        return total == null ? feitos + " exercícios" : feitos + " de " + total + " exercícios";
    }

    public boolean completo() {
        return total != null && feitos >= total;
    }
}
