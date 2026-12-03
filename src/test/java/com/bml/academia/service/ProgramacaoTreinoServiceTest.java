package com.bml.academia.service;

import com.bml.academia.entity.Aluno;
import com.bml.academia.entity.Exercicio;
import com.bml.academia.entity.ProgramacaoTreino;
import com.bml.academia.entity.Serie;
import com.bml.academia.entity.Treino;
import com.bml.academia.entity.Usuario;
import com.bml.academia.enums.GrupoMuscular;
import com.bml.academia.enums.Perfil;
import com.bml.academia.enums.Status;
import com.bml.academia.enums.TipoExercicio;
import com.bml.academia.exception.RegraNegocioException;
import com.bml.academia.mapper.TreinoMapper;
import com.bml.academia.repository.AlunoRepository;
import com.bml.academia.repository.ExecucaoExercicioRepository;
import com.bml.academia.repository.ExecucaoTreinoRepository;
import com.bml.academia.repository.ProgramacaoTreinoRepository;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testes unitários da entrega de modelos aos alunos (cópia) e da ordem da sequência.
 */
@ExtendWith(MockitoExtension.class)
class ProgramacaoTreinoServiceTest {

    @Mock
    private ProgramacaoTreinoRepository programacaoRepository;

    @Mock
    private AlunoRepository alunoRepository;

    @Mock
    private TreinoRepository treinoRepository;

    @Mock
    private SerieRepository serieRepository;

    @Mock
    private ExecucaoTreinoRepository execucaoTreinoRepository;

    @Mock
    private ExecucaoExercicioRepository execucaoExercicioRepository;

    private ProgramacaoTreinoService service;

    private final Aluno aluno = comId(new Aluno("Ana", "52998224725", LocalDate.of(2000, 1, 1),
            "ana@exemplo.com", null, LocalDate.now(), new Usuario("ana", "x", Perfil.ALUNO)), 1L);

    @BeforeEach
    void setUp() {
        service = new ProgramacaoTreinoService(programacaoRepository, alunoRepository, treinoRepository,
                serieRepository, execucaoTreinoRepository, execucaoExercicioRepository, new TreinoMapper());
    }

    @Test
    @DisplayName("Associar copia o modelo e as séries para o aluno, sem alterar o modelo")
    @SuppressWarnings("unchecked")
    void associarCopiaModelo() {
        Treino modelo = treino(2L, "B", Status.ATIVO);
        Serie serie = new Serie(modelo, new Exercicio("Remada", null, GrupoMuscular.COSTAS, TipoExercicio.MUSCULACAO, null),
                4, 12, new BigDecimal("35"), 60, "Coluna reta", 1);
        when(alunoRepository.findById(1L)).thenReturn(Optional.of(aluno));
        when(treinoRepository.findById(2L)).thenReturn(Optional.of(modelo));
        when(treinoRepository.save(any(Treino.class))).thenAnswer(inv -> comId(inv.getArgument(0), 20L));
        when(serieRepository.listarPorTreino(2L)).thenReturn(List.of(serie));
        when(programacaoRepository.listarPorAluno(1L)).thenReturn(new ArrayList<>());

        Long copiaId = service.associar(1L, 2L);

        ArgumentCaptor<Treino> treinoCaptor = ArgumentCaptor.forClass(Treino.class);
        verify(treinoRepository).save(treinoCaptor.capture());
        Treino copia = treinoCaptor.getValue();
        assertThat(copiaId).isEqualTo(20L);
        assertThat(copia.isModelo()).isFalse();
        assertThat(copia.getAluno()).isSameAs(aluno);
        assertThat(copia.getOrigem()).isSameAs(modelo);
        assertThat(copia.getNome()).isEqualTo(modelo.getNome());

        ArgumentCaptor<List<Serie>> seriesCaptor = ArgumentCaptor.forClass(List.class);
        verify(serieRepository).saveAll(seriesCaptor.capture());
        Serie copiaSerie = seriesCaptor.getValue().getFirst();
        assertThat(copiaSerie).isNotSameAs(serie);
        assertThat(copiaSerie.getTreino()).isSameAs(copia);
        assertThat(copiaSerie.getPesoSugerido()).isEqualByComparingTo("35");
        assertThat(copiaSerie.getObservacoes()).isEqualTo("Coluna reta");
        assertThat(serie.getTreino()).isSameAs(modelo);  // o modelo não foi tocado

        ArgumentCaptor<ProgramacaoTreino> programacaoCaptor = ArgumentCaptor.forClass(ProgramacaoTreino.class);
        verify(programacaoRepository).save(programacaoCaptor.capture());
        assertThat(programacaoCaptor.getValue().getTreino()).isSameAs(copia);
    }

    @Test
    @DisplayName("Cópia entra na posição do seu identificador (B entre A e C)")
    void associarPorIdentificador() {
        List<ProgramacaoTreino> atuais = new ArrayList<>(List.of(
                programacao(treino(1L, "A", Status.ATIVO), 1),
                programacao(treino(3L, "C", Status.ATIVO), 2)));
        when(alunoRepository.findById(1L)).thenReturn(Optional.of(aluno));
        when(treinoRepository.findById(2L)).thenReturn(Optional.of(treino(2L, "B", Status.ATIVO)));
        when(treinoRepository.save(any(Treino.class))).thenAnswer(inv -> inv.getArgument(0));
        when(programacaoRepository.listarPorAluno(1L)).thenReturn(atuais);

        service.associar(1L, 2L);

        ArgumentCaptor<ProgramacaoTreino> captor = ArgumentCaptor.forClass(ProgramacaoTreino.class);
        verify(programacaoRepository).save(captor.capture());
        assertThat(captor.getValue().getOrdem()).isEqualTo(2);
        assertThat(atuais.get(0).getOrdem()).isEqualTo(1);  // A continua em 1º
        assertThat(atuais.get(1).getOrdem()).isEqualTo(3);  // C passou para 3º
    }

    @Test
    @DisplayName("Modelo inativo não pode ser associado")
    void modeloInativo() {
        when(alunoRepository.findById(1L)).thenReturn(Optional.of(aluno));
        when(treinoRepository.findById(2L)).thenReturn(Optional.of(treino(2L, "B", Status.INATIVO)));

        assertThatThrownBy(() -> service.associar(1L, 2L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("ativos");
        verify(treinoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Treino de outro aluno não pode ser usado como modelo")
    void naoCopiaTreinoDeAluno() {
        Treino deOutroAluno = treino(2L, "B", Status.ATIVO).copiarPara(aluno, LocalDate.now());
        when(alunoRepository.findById(1L)).thenReturn(Optional.of(aluno));
        when(treinoRepository.findById(9L)).thenReturn(Optional.of(deOutroAluno));

        assertThatThrownBy(() -> service.associar(1L, 9L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("não encontrado");
        verify(treinoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Aluno que já tem um treino com o mesmo nome não recebe outra cópia")
    void nomeRepetidoNoAluno() {
        when(alunoRepository.findById(1L)).thenReturn(Optional.of(aluno));
        when(treinoRepository.findById(2L)).thenReturn(Optional.of(treino(2L, "B", Status.ATIVO)));
        when(treinoRepository.existsByAlunoIdAndNomeIgnoreCase(1L, "Treino B")).thenReturn(true);

        assertThatThrownBy(() -> service.associar(1L, 2L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("já possui");
        verify(serieRepository, never()).saveAll(anyList());
    }

    @Test
    @DisplayName("Remover apaga a cópia do aluno e as suas séries")
    void removerApagaCopia() {
        Treino copia = comId(treino(2L, "B", Status.ATIVO).copiarPara(aluno, LocalDate.now()), 20L);
        ProgramacaoTreino item = comId(programacao(copia, 1), 11L);
        when(programacaoRepository.listarPorAluno(1L)).thenReturn(List.of(item));

        service.remover(1L, 11L);

        verify(programacaoRepository).delete(item);
        verify(serieRepository).deleteAll(List.of());
        verify(treinoRepository).delete(copia);
    }

    @Test
    @DisplayName("Descer troca o treino com o seguinte na sequência")
    void descer() {
        List<ProgramacaoTreino> atuais = List.of(
                comId(programacao(treino(1L, "A", Status.ATIVO), 1), 11L),
                comId(programacao(treino(2L, "B", Status.ATIVO), 2), 12L));
        when(programacaoRepository.listarPorAluno(1L)).thenReturn(atuais);

        service.mover(1L, 11L, 1);

        assertThat(atuais.get(0).getOrdem()).isEqualTo(2);
        assertThat(atuais.get(1).getOrdem()).isEqualTo(1);
    }

    // ------------------------------------------------------------------ apoio

    private ProgramacaoTreino programacao(Treino treino, int ordem) {
        return new ProgramacaoTreino(aluno, treino, ordem);
    }

    private static Treino treino(Long id, String identificador, Status status) {
        return comId(new Treino("Treino " + identificador, null, identificador, status, LocalDate.now()), id);
    }

    private static <T> T comId(T entidade, Long id) {
        ReflectionTestUtils.setField(entidade, "id", id);
        return entidade;
    }
}
