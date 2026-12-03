package com.bml.academia.controller.aluno;

import com.bml.academia.entity.Aluno;
import com.bml.academia.entity.ExecucaoTreino;
import com.bml.academia.entity.Serie;
import com.bml.academia.entity.Treino;
import com.bml.academia.repository.AlunoRepository;
import com.bml.academia.repository.ExecucaoTreinoRepository;
import com.bml.academia.repository.ProgramacaoTreinoRepository;
import com.bml.academia.repository.SerieRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes de integração do progresso e do histórico do aluno de demonstração.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(username = "aluno", roles = "ALUNO")
class AlunoProgressoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AlunoRepository alunoRepository;

    @Autowired
    private ProgramacaoTreinoRepository programacaoRepository;

    @Autowired
    private SerieRepository serieRepository;

    @Autowired
    private ExecucaoTreinoRepository execucaoTreinoRepository;

    @Test
    @DisplayName("Sem treinos finalizados, a tela mostra os números zerados e o aviso")
    void semHistorico() throws Exception {
        mockMvc.perform(get("/aluno/progresso"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"progresso-total\">0<")))
                .andExpect(content().string(containsString("Nenhum treino finalizado ainda")));
    }

    @Test
    @DisplayName("Treino finalizado aparece no histórico e nos números")
    void treinoFinalizadoNoHistorico() throws Exception {
        finalizarTreinoA(2);

        mockMvc.perform(get("/aluno/progresso"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"progresso-total\">1<")))
                .andExpect(content().string(containsString("id=\"progresso-mes\">1<")))
                .andExpect(content().string(containsString("Peito e Tríceps")))
                .andExpect(content().string(containsString("2 de ")))
                .andExpect(content().string(not(containsString("Nenhum treino finalizado ainda"))));
    }

    @Test
    @DisplayName("O detalhe mostra a prescrição do dia, mesmo depois de o treino ser editado")
    void detalheGuardaPrescricao() throws Exception {
        Serie serie = seriesDoA().getFirst();
        String prescricaoOriginal = serie.getSeries() + " × " + serie.getRepeticoes();
        finalizarTreinoA(1);
        ExecucaoTreino execucao = execucaoTreinoRepository
                .findFirstByAlunoIdAndConcluidaEmIsNotNullOrderByConcluidaEmDesc(alunoDemo().getId()).orElseThrow();

        // O admin muda a prescrição depois do treino
        serie.atualizar(serie.getExercicio(), serie.getSeries() + 2, serie.getRepeticoes() + 3, new BigDecimal("99"), null, null);

        mockMvc.perform(get("/aluno/progresso/{id}", execucao.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(serie.getExercicio().getNome())))
                .andExpect(content().string(containsString(prescricaoOriginal)))
                .andExpect(content().string(not(containsString("99 kg"))));
    }

    @Test
    @DisplayName("Sessão em andamento não aparece como treino finalizado (404)")
    void sessaoEmAndamentoNaoTemDetalhe() throws Exception {
        alternar(seriesDoA().getFirst());
        ExecucaoTreino emAndamento = execucaoTreinoRepository
                .findFirstByAlunoIdAndConcluidaEmIsNullOrderByIniciadaEmDesc(alunoDemo().getId()).orElseThrow();

        mockMvc.perform(get("/aluno/progresso/{id}", emAndamento.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Usuário sem cadastro de aluno não vê o histórico de ninguém (404)")
    @WithMockUser(username = "admin", roles = "ALUNO")
    void detalheDeOutroAluno() throws Exception {
        Aluno aluno = alunoDemo();
        Treino a = programacaoRepository.listarPorAluno(aluno.getId()).getFirst().getTreino();
        ExecucaoTreino execucao = new ExecucaoTreino(aluno, a, LocalDateTime.now().minusHours(1));
        execucao.concluir(LocalDateTime.now(), 4);
        execucaoTreinoRepository.save(execucao);

        // "admin" não tem cadastro de aluno: a busca falha antes de chegar ao treino
        mockMvc.perform(get("/aluno/progresso/{id}", execucao.getId()))
                .andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------------ apoio

    /** Marca os primeiros exercícios do treino A e finaliza. */
    private void finalizarTreinoA(int exercicios) throws Exception {
        List<Serie> series = seriesDoA();
        for (int i = 0; i < exercicios; i++) {
            alternar(series.get(i));
        }
        mockMvc.perform(post("/aluno/treino/finalizar").with(csrf()))
                .andExpect(status().is3xxRedirection());
    }

    private void alternar(Serie serie) throws Exception {
        mockMvc.perform(post("/aluno/treino/series/{id}/alternar", serie.getId()).with(csrf()))
                .andExpect(status().is3xxRedirection());
    }

    private List<Serie> seriesDoA() {
        Treino a = programacaoRepository.listarPorAluno(alunoDemo().getId()).getFirst().getTreino();
        return serieRepository.listarPorTreino(a.getId());
    }

    private Aluno alunoDemo() {
        return alunoRepository.findByUsuarioUsername("aluno").orElseThrow();
    }

}
