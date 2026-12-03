package com.bml.academia.service;

import com.bml.academia.dto.SerieForm;
import com.bml.academia.entity.Exercicio;
import com.bml.academia.entity.Serie;
import com.bml.academia.entity.Treino;
import com.bml.academia.enums.GrupoMuscular;
import com.bml.academia.enums.Status;
import com.bml.academia.enums.TipoExercicio;
import com.bml.academia.exception.RecursoNaoEncontradoException;
import com.bml.academia.exception.RegraNegocioException;
import com.bml.academia.mapper.SerieMapper;
import com.bml.academia.repository.ExecucaoExercicioRepository;
import com.bml.academia.repository.ExercicioRepository;
import com.bml.academia.repository.SerieRepository;
import com.bml.academia.repository.TreinoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testes unitários das regras de exercícios dentro do treino (séries).
 */
@ExtendWith(MockitoExtension.class)
class SerieServiceTest {

    @Mock
    private SerieRepository serieRepository;

    @Mock
    private TreinoRepository treinoRepository;

    @Mock
    private ExercicioRepository exercicioRepository;

    @Mock
    private ExecucaoExercicioRepository execucaoExercicioRepository;

    private SerieService serieService;

    private final Treino treino = comId(new Treino("Peito e Tríceps", null, "A", Status.ATIVO, LocalDate.now()), 1L);

    @BeforeEach
    void setUp() {
        serieService = new SerieService(serieRepository, treinoRepository, exercicioRepository, execucaoExercicioRepository,
                new SerieMapper(new ExercicioImagemResolver()));
    }

    @Test
    @DisplayName("Adicionar coloca o exercício no fim do treino")
    void adicionarNoFim() {
        Exercicio supino = exercicio(10L, "Supino reto");
        when(treinoRepository.findById(1L)).thenReturn(Optional.of(treino));
        when(exercicioRepository.findById(10L)).thenReturn(Optional.of(supino));
        when(serieRepository.maiorOrdem(1L)).thenReturn(3);

        serieService.adicionar(1L, formulario(10L));

        ArgumentCaptor<Serie> captor = ArgumentCaptor.forClass(Serie.class);
        verify(serieRepository).save(captor.capture());
        assertThat(captor.getValue().getOrdem()).isEqualTo(4);
        assertThat(captor.getValue().getExercicio()).isSameAs(supino);
    }

    @Test
    @DisplayName("O mesmo exercício não pode aparecer duas vezes no treino")
    void exercicioRepetido() {
        when(treinoRepository.findById(1L)).thenReturn(Optional.of(treino));
        when(exercicioRepository.findById(10L)).thenReturn(Optional.of(exercicio(10L, "Supino reto")));
        when(serieRepository.existsByTreinoIdAndExercicioId(1L, 10L)).thenReturn(true);

        assertThatThrownBy(() -> serieService.adicionar(1L, formulario(10L)))
                .isInstanceOf(RegraNegocioException.class)
                .hasFieldOrPropertyWithValue("campo", "exercicioId");
        verify(serieRepository, never()).save(any());
    }

    @Test
    @DisplayName("Subir troca a ordem com o exercício anterior")
    void subirTrocaOrdem() {
        List<Serie> series = tresSeries();
        when(serieRepository.listarPorTreino(1L)).thenReturn(series);

        serieService.mover(1L, 102L, -1);

        assertThat(series.get(0).getOrdem()).isEqualTo(2);  // id 101 desceu
        assertThat(series.get(1).getOrdem()).isEqualTo(1);  // id 102 subiu
        assertThat(series.get(2).getOrdem()).isEqualTo(3);
    }

    @Test
    @DisplayName("O primeiro exercício não sobe (nada muda)")
    void primeiroNaoSobe() {
        List<Serie> series = tresSeries();
        when(serieRepository.listarPorTreino(1L)).thenReturn(series);

        serieService.mover(1L, 101L, -1);

        assertThat(series).extracting(Serie::getOrdem).containsExactly(1, 2, 3);
    }

    @Test
    @DisplayName("Remover renumera os exercícios restantes sem buracos")
    void removerRenumera() {
        List<Serie> series = tresSeries();
        when(serieRepository.listarPorTreino(1L)).thenReturn(series);

        serieService.remover(1L, 101L);

        verify(serieRepository).delete(series.get(0));
        assertThat(series.get(1).getOrdem()).isEqualTo(1);
        assertThat(series.get(2).getOrdem()).isEqualTo(2);
    }

    @Test
    @DisplayName("Série que não pertence ao treino resulta em 404")
    void serieDeOutroTreino() {
        when(serieRepository.listarPorTreino(1L)).thenReturn(tresSeries());

        assertThatThrownBy(() -> serieService.mover(1L, 999L, 1))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    // ------------------------------------------------------------------ apoio

    private List<Serie> tresSeries() {
        List<Serie> series = new ArrayList<>();
        for (int i = 1; i <= 3; i++) {
            Serie serie = new Serie(treino, exercicio(10L + i, "Exercício " + i), 3, 12, null, 60, null, i);
            series.add(comId(serie, 100L + i));
        }
        return series;
    }

    private static SerieForm formulario(Long exercicioId) {
        SerieForm form = new SerieForm();
        form.setExercicioId(exercicioId);
        return form;
    }

    private static Exercicio exercicio(Long id, String nome) {
        return comId(new Exercicio(nome, null, GrupoMuscular.PEITO, TipoExercicio.MUSCULACAO, null), id);
    }

    private static <T> T comId(T entidade, Long id) {
        ReflectionTestUtils.setField(entidade, "id", id);
        return entidade;
    }
}
