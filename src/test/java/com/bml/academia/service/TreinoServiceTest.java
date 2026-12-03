package com.bml.academia.service;

import com.bml.academia.dto.TreinoForm;
import com.bml.academia.entity.Aluno;
import com.bml.academia.entity.Treino;
import com.bml.academia.entity.Usuario;
import com.bml.academia.enums.Perfil;
import com.bml.academia.enums.Status;
import com.bml.academia.exception.RegraNegocioException;
import com.bml.academia.mapper.TreinoMapper;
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
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testes unitários das regras de treino (modelos e treinos de alunos).
 */
@ExtendWith(MockitoExtension.class)
class TreinoServiceTest {

    @Mock
    private TreinoRepository treinoRepository;

    @Mock
    private SerieRepository serieRepository;

    private TreinoService treinoService;

    @BeforeEach
    void setUp() {
        treinoService = new TreinoService(treinoRepository, serieRepository, new TreinoMapper());
    }

    @Test
    @DisplayName("Cadastro cria um modelo com identificador e textos normalizados")
    void cadastrarNormaliza() {
        when(treinoRepository.save(any(Treino.class))).thenAnswer(inv -> inv.getArgument(0));

        TreinoForm form = formulario();
        form.setIdentificador(" d ");
        form.setNome("  Ombros e Abdômen ");
        form.setDescricao("   ");
        treinoService.cadastrar(form);

        ArgumentCaptor<Treino> captor = ArgumentCaptor.forClass(Treino.class);
        verify(treinoRepository).save(captor.capture());
        Treino salvo = captor.getValue();
        assertThat(salvo.isModelo()).isTrue();
        assertThat(salvo.getIdentificador()).isEqualTo("D");
        assertThat(salvo.getNome()).isEqualTo("Ombros e Abdômen");
        assertThat(salvo.getDescricao()).isNull();
        assertThat(salvo.getDataCriacao()).isEqualTo(LocalDate.now());
    }

    @Test
    @DisplayName("Nome repetido entre os modelos é rejeitado no campo nome")
    void nomeDuplicado() {
        when(treinoRepository.existsByAlunoIsNullAndNomeIgnoreCase("Ombros e Abdômen")).thenReturn(true);

        assertThatThrownBy(() -> treinoService.cadastrar(formulario()))
                .isInstanceOf(RegraNegocioException.class)
                .hasFieldOrPropertyWithValue("campo", "nome");
    }

    @Test
    @DisplayName("Treino de aluno confere o nome só entre os treinos do mesmo aluno")
    void atualizarTreinoDeAlunoValidaNoAluno() {
        Treino copia = modelo().copiarPara(aluno(), LocalDate.now());
        ReflectionTestUtils.setField(copia, "id", 5L);
        when(treinoRepository.findById(5L)).thenReturn(Optional.of(copia));

        TreinoForm form = formulario();
        form.setNome("Pernas da Ana");
        treinoService.atualizar(5L, form);

        verify(treinoRepository).existsByAlunoIdAndNomeIgnoreCaseAndIdNot(7L, "Pernas da Ana", 5L);
        verify(treinoRepository, never()).existsByAlunoIsNullAndNomeIgnoreCaseAndIdNot(any(), any());
        assertThat(copia.getNome()).isEqualTo("Pernas da Ana");
    }

    @Test
    @DisplayName("Excluir modelo mantém as cópias dos alunos e remove as séries do modelo")
    void excluirModelo() {
        Treino modelo = modelo();
        Treino copia = modelo.copiarPara(aluno(), LocalDate.now());
        when(treinoRepository.findById(1L)).thenReturn(Optional.of(modelo));
        when(treinoRepository.findByOrigemId(1L)).thenReturn(List.of(copia));

        treinoService.excluir(1L);

        assertThat(copia.getOrigem()).isNull();
        verify(serieRepository).excluirPorTreino(1L);
        verify(treinoRepository).delete(modelo);
    }

    @Test
    @DisplayName("Treino de aluno não é excluído pela tela de modelos")
    void excluirTreinoDeAluno() {
        Treino copia = modelo().copiarPara(aluno(), LocalDate.now());
        when(treinoRepository.findById(5L)).thenReturn(Optional.of(copia));

        assertThatThrownBy(() -> treinoService.excluir(5L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("treino de aluno");
        verify(treinoRepository, never()).delete(any());
    }

    private TreinoForm formulario() {
        TreinoForm form = new TreinoForm();
        form.setIdentificador("D");
        form.setNome("Ombros e Abdômen");
        form.setStatus(Status.ATIVO);
        return form;
    }

    private Treino modelo() {
        Treino treino = new Treino("Pernas", null, "C", Status.ATIVO, LocalDate.now());
        ReflectionTestUtils.setField(treino, "id", 1L);
        return treino;
    }

    private Aluno aluno() {
        Aluno aluno = new Aluno("Ana", null, LocalDate.of(2000, 1, 1), "ana@exemplo.com", "(11) 90000-0000",
                LocalDate.now(), new Usuario("ana", "x", Perfil.ALUNO));
        ReflectionTestUtils.setField(aluno, "id", 7L);
        return aluno;
    }
}
