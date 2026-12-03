package com.bml.academia.service;

import com.bml.academia.dto.ProgressoAlunoDTO;
import com.bml.academia.dto.SemanaDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Testes unitários do cálculo de progresso (datas fixas, sem banco).
 * Referência: quarta-feira, 02/12/2026; a semana atual começa na segunda, 30/11.
 */
class ProgressoAlunoServiceTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 2);

    @Test
    @DisplayName("Sem treinos: tudo zerado, 8 semanas vazias terminando na atual")
    void semTreinos() {
        ProgressoAlunoDTO progresso = ProgressoAlunoService.calcular(0, List.of(), HOJE);

        assertThat(progresso.temTreinos()).isFalse();
        assertThat(progresso.semanasSeguidas()).isZero();
        assertThat(progresso.semanas()).hasSize(8);
        assertThat(progresso.semanas()).extracting(SemanaDTO::quantidade).containsOnly(0L);
        assertThat(progresso.semanas().getLast().rotulo()).isEqualTo("30/11");
        assertThat(progresso.semanas().getLast().atual()).isTrue();
        assertThat(progresso.semanas().getFirst().rotulo()).isEqualTo("12/10");
    }

    @Test
    @DisplayName("Conta treinos por semana, no mês e a altura relativa das barras")
    void contagens() {
        List<LocalDateTime> conclusoes = List.of(
                LocalDateTime.of(2026, 12, 1, 19, 0),   // semana atual, dezembro
                LocalDateTime.of(2026, 11, 30, 7, 0),   // semana atual (segunda), novembro
                LocalDateTime.of(2026, 11, 25, 18, 0),  // semana passada
                LocalDateTime.of(2026, 11, 29, 10, 0)); // domingo = ainda a semana passada

        ProgressoAlunoDTO progresso = ProgressoAlunoService.calcular(10, conclusoes, HOJE);

        assertThat(progresso.totalTreinos()).isEqualTo(10);
        assertThat(progresso.treinosNoMes()).isEqualTo(1);
        SemanaDTO atual = progresso.semanas().get(7);
        SemanaDTO passada = progresso.semanas().get(6);
        assertThat(atual.quantidade()).isEqualTo(2);
        assertThat(passada.quantidade()).isEqualTo(2);
        assertThat(atual.altura()).isEqualTo(100);
        assertThat(progresso.semanas().get(5).altura()).isZero();
    }

    @Test
    @DisplayName("Semanas seguidas: a semana atual sem treino ainda não quebra a sequência")
    void semanasSeguidas() {
        List<LocalDateTime> conclusoes = List.of(
                LocalDateTime.of(2026, 11, 26, 18, 0),  // semana passada
                LocalDateTime.of(2026, 11, 18, 18, 0),  // 2 semanas atrás
                LocalDateTime.of(2026, 11, 3, 18, 0));  // 4 semanas atrás (houve um buraco antes)

        assertThat(ProgressoAlunoService.calcular(3, conclusoes, HOJE).semanasSeguidas()).isEqualTo(2);

        List<LocalDateTime> comSemanaAtual = new java.util.ArrayList<>(conclusoes);
        comSemanaAtual.add(LocalDateTime.of(2026, 12, 2, 8, 0));
        assertThat(ProgressoAlunoService.calcular(4, comSemanaAtual, HOJE).semanasSeguidas()).isEqualTo(3);
    }
}
