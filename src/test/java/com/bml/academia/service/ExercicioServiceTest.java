package com.bml.academia.service;

import com.bml.academia.dto.ExercicioDTO;
import com.bml.academia.dto.ExercicioForm;
import com.bml.academia.entity.Exercicio;
import com.bml.academia.enums.GrupoMuscular;
import com.bml.academia.enums.TipoExercicio;
import com.bml.academia.exception.RecursoNaoEncontradoException;
import com.bml.academia.exception.RegraNegocioException;
import com.bml.academia.mapper.ExercicioMapper;
import com.bml.academia.repository.ExecucaoExercicioRepository;
import com.bml.academia.repository.ExercicioRepository;
import com.bml.academia.repository.SerieRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testes unitários das regras do catálogo de exercícios.
 */
@ExtendWith(MockitoExtension.class)
class ExercicioServiceTest {

    @Mock
    private ExercicioRepository exercicioRepository;

    @Mock
    private SerieRepository serieRepository;

    @Mock
    private ExecucaoExercicioRepository execucaoExercicioRepository;

    private ExercicioService exercicioService;

    @BeforeEach
    void setUp() {
        ExercicioMapper mapper = new ExercicioMapper(new ExercicioImagemResolver());
        exercicioService = new ExercicioService(exercicioRepository, serieRepository, execucaoExercicioRepository, mapper);
    }

    @Test
    @DisplayName("Cadastro normaliza textos e grava imagem vazia como nula")
    void cadastrarNormalizaDados() {
        when(exercicioRepository.save(any(Exercicio.class))).thenAnswer(inv -> inv.getArgument(0));

        ExercicioForm form = formulario();
        form.setNome("  Supino reto  ");
        form.setImagemUrl("   ");
        exercicioService.cadastrar(form);

        ArgumentCaptor<Exercicio> captor = ArgumentCaptor.forClass(Exercicio.class);
        verify(exercicioRepository).save(captor.capture());
        assertThat(captor.getValue().getNome()).isEqualTo("Supino reto");
        assertThat(captor.getValue().getImagemUrl()).isNull();
        assertThat(captor.getValue().getGrupoMuscular()).isEqualTo(GrupoMuscular.PEITO);
    }

    @Test
    @DisplayName("Cadastro com nome já existente (ignorando maiúsculas) é rejeitado")
    void cadastrarNomeDuplicado() {
        when(exercicioRepository.existsByNomeIgnoreCase("Supino reto")).thenReturn(true);

        assertThatThrownBy(() -> exercicioService.cadastrar(formulario()))
                .isInstanceOf(RegraNegocioException.class)
                .hasFieldOrPropertyWithValue("campo", "nome");
        verify(exercicioRepository, never()).save(any());
    }

    @Test
    @DisplayName("Atualizar exercício inexistente lança RecursoNaoEncontradoException")
    void atualizarInexistente() {
        when(exercicioRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> exercicioService.atualizar(9L, formulario()))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    @DisplayName("Atualizar valida o nome ignorando o próprio exercício")
    void atualizarIgnoraProprioNome() {
        Exercicio existente = exercicioExistente(null);
        when(exercicioRepository.findById(1L)).thenReturn(Optional.of(existente));

        ExercicioForm form = formulario();
        form.setImagemUrl("/images/exercicios/supino.gif");
        exercicioService.atualizar(1L, form);

        verify(exercicioRepository).existsByNomeIgnoreCaseAndIdNot("Supino reto", 1L);
        assertThat(existente.getImagemUrl()).isEqualTo("/images/exercicios/supino.gif");
    }

    @Test
    @DisplayName("Excluir exercício inexistente lança RecursoNaoEncontradoException")
    void excluirInexistente() {
        when(exercicioRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> exercicioService.excluir(9L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    @DisplayName("Excluir remove o exercício existente")
    void excluirExistente() {
        Exercicio existente = exercicioExistente(null);
        when(exercicioRepository.findById(1L)).thenReturn(Optional.of(existente));

        exercicioService.excluir(1L);

        verify(exercicioRepository).delete(existente);
    }

    @Test
    @DisplayName("Excluir exercício usado em algum treino é bloqueado")
    void excluirEmUso() {
        when(exercicioRepository.findById(1L)).thenReturn(Optional.of(exercicioExistente(null)));
        when(serieRepository.existsByExercicioId(1L)).thenReturn(true);

        assertThatThrownBy(() -> exercicioService.excluir(1L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("faz parte de algum treino");
        verify(exercicioRepository, never()).delete(any());
    }

    @Test
    @DisplayName("Excluir exercício que aparece no histórico dos alunos é bloqueado")
    void excluirComHistorico() {
        when(exercicioRepository.findById(1L)).thenReturn(Optional.of(exercicioExistente(null)));
        when(execucaoExercicioRepository.existsByExercicioId(1L)).thenReturn(true);

        assertThatThrownBy(() -> exercicioService.excluir(1L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("histórico");
        verify(exercicioRepository, never()).delete(any());
    }

    @Test
    @DisplayName("Listagem resolve a imagem padrão para exercícios sem GIF")
    void listarResolveImagemPadrao() {
        Pageable pageable = PageRequest.of(0, 12);
        Page<Exercicio> pagina = new PageImpl<>(List.of(
                exercicioExistente(null),
                exercicioExistente("/images/exercicios/supino.gif")), pageable, 2);
        when(exercicioRepository.buscar(null, null, pageable)).thenReturn(pagina);

        List<ExercicioDTO> resultado = exercicioService.listar("  ", null, pageable).getContent();

        assertThat(resultado.get(0).imagemUrl()).isEqualTo(ExercicioImagemResolver.IMAGEM_PADRAO);
        assertThat(resultado.get(0).possuiImagem()).isFalse();
        assertThat(resultado.get(1).imagemUrl()).isEqualTo("/images/exercicios/supino.gif");
        assertThat(resultado.get(1).possuiImagem()).isTrue();
    }

    private ExercicioForm formulario() {
        ExercicioForm form = new ExercicioForm();
        form.setNome("Supino reto");
        form.setDescricao("Descrição");
        form.setGrupoMuscular(GrupoMuscular.PEITO);
        form.setTipo(TipoExercicio.MUSCULACAO);
        return form;
    }

    private Exercicio exercicioExistente(String imagemUrl) {
        Exercicio exercicio = new Exercicio("Supino reto", "Descrição", GrupoMuscular.PEITO,
                TipoExercicio.MUSCULACAO, imagemUrl);
        ReflectionTestUtils.setField(exercicio, "id", 1L);
        return exercicio;
    }
}
