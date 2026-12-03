package com.bml.academia.service;

import com.bml.academia.entity.Aluno;
import com.bml.academia.entity.ExecucaoTreino;
import com.bml.academia.entity.ProgramacaoTreino;
import com.bml.academia.entity.Treino;
import com.bml.academia.entity.Usuario;
import com.bml.academia.enums.Perfil;
import com.bml.academia.enums.Status;
import com.bml.academia.repository.ExecucaoTreinoRepository;
import com.bml.academia.repository.ProgramacaoTreinoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * Testes unitários do rodízio de treinos (A → B → C → A).
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProximoTreinoServiceTest {

    private static final Long ALUNO_ID = 1L;

    @Mock
    private ProgramacaoTreinoRepository programacaoRepository;

    @Mock
    private ExecucaoTreinoRepository execucaoRepository;

    private ProximoTreinoService service;

    private final Aluno aluno = comId(new Aluno("Ana", null, LocalDate.of(2000, 1, 1),
            "ana@exemplo.com", null, LocalDate.now(), new Usuario("ana", "x", Perfil.ALUNO)), ALUNO_ID);

    private final Treino a = treino(1L, "A", Status.ATIVO);
    private final Treino b = treino(2L, "B", Status.ATIVO);
    private final Treino c = treino(3L, "C", Status.ATIVO);

    @BeforeEach
    void setUp() {
        service = new ProximoTreinoService(programacaoRepository, execucaoRepository);
        when(execucaoRepository.findFirstByAlunoIdAndConcluidaEmIsNullOrderByIniciadaEmDesc(ALUNO_ID))
                .thenReturn(Optional.empty());
        when(execucaoRepository.findFirstByAlunoIdAndConcluidaEmIsNotNullOrderByConcluidaEmDesc(ALUNO_ID))
                .thenReturn(Optional.empty());
    }

    @Test
    @DisplayName("Sem treinos na sequência não há treino atual")
    void semTreinos() {
        sequencia();

        assertThat(service.treinoAtual(ALUNO_ID)).isEmpty();
    }

    @Test
    @DisplayName("Sem histórico, o atual é o primeiro da sequência")
    void semHistorico() {
        sequencia(a, b, c);

        assertThat(service.treinoAtual(ALUNO_ID)).contains(a);
    }

    @Test
    @DisplayName("Depois de finalizar o A, o atual é o B")
    void seguinteAoFinalizado() {
        sequencia(a, b, c);
        ultimoFinalizado(a);

        assertThat(service.treinoAtual(ALUNO_ID)).contains(b);
    }

    @Test
    @DisplayName("Depois do último da sequência, volta para o primeiro")
    void voltaAoInicio() {
        sequencia(a, b, c);
        ultimoFinalizado(c);

        assertThat(service.treinoAtual(ALUNO_ID)).contains(a);
    }

    @Test
    @DisplayName("Treino em andamento continua sendo o atual")
    void emAndamento() {
        sequencia(a, b, c);
        ultimoFinalizado(a);
        when(execucaoRepository.findFirstByAlunoIdAndConcluidaEmIsNullOrderByIniciadaEmDesc(ALUNO_ID))
                .thenReturn(Optional.of(new ExecucaoTreino(aluno, c, LocalDateTime.now())));

        assertThat(service.treinoAtual(ALUNO_ID)).contains(c);
    }

    @Test
    @DisplayName("Treinos inativos são pulados")
    void pulaInativo() {
        Treino bInativo = treino(2L, "B", Status.INATIVO);
        sequencia(a, bInativo, c);
        ultimoFinalizado(a);

        assertThat(service.treinoAtual(ALUNO_ID)).contains(c);
    }

    @Test
    @DisplayName("Se o último finalizado saiu da sequência, recomeça pelo primeiro")
    void finalizadoRemovido() {
        sequencia(a, b, c);
        ExecucaoTreino execucao = finalizada(treino(99L, "X", Status.ATIVO));
        execucao.desvincularTreino();
        when(execucaoRepository.findFirstByAlunoIdAndConcluidaEmIsNotNullOrderByConcluidaEmDesc(ALUNO_ID))
                .thenReturn(Optional.of(execucao));

        assertThat(service.treinoAtual(ALUNO_ID)).contains(a);
    }

    // ------------------------------------------------------------------ apoio

    private void sequencia(Treino... treinos) {
        List<ProgramacaoTreino> itens = new java.util.ArrayList<>();
        for (int i = 0; i < treinos.length; i++) {
            itens.add(new ProgramacaoTreino(aluno, treinos[i], i + 1));
        }
        when(programacaoRepository.listarPorAluno(ALUNO_ID)).thenReturn(itens);
    }

    private void ultimoFinalizado(Treino treino) {
        when(execucaoRepository.findFirstByAlunoIdAndConcluidaEmIsNotNullOrderByConcluidaEmDesc(ALUNO_ID))
                .thenReturn(Optional.of(finalizada(treino)));
    }

    private ExecucaoTreino finalizada(Treino treino) {
        ExecucaoTreino execucao = new ExecucaoTreino(aluno, treino, LocalDateTime.now().minusHours(1));
        execucao.concluir(LocalDateTime.now(), 3);
        return execucao;
    }

    private static Treino treino(Long id, String identificador, Status status) {
        return comId(new Treino("Treino " + identificador, null, identificador, status, LocalDate.now()), id);
    }

    private static <T> T comId(T entidade, Long id) {
        ReflectionTestUtils.setField(entidade, "id", id);
        return entidade;
    }
}
