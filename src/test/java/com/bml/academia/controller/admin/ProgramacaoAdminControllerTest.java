package com.bml.academia.controller.admin;

import com.bml.academia.entity.Aluno;
import com.bml.academia.entity.ProgramacaoTreino;
import com.bml.academia.entity.Serie;
import com.bml.academia.entity.Treino;
import com.bml.academia.enums.Status;
import com.bml.academia.repository.AlunoRepository;
import com.bml.academia.repository.ProgramacaoTreinoRepository;
import com.bml.academia.repository.SerieRepository;
import com.bml.academia.repository.TreinoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.stringContainsInOrder;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes de integração da tela de treinos do aluno (aluno de demonstração com A → B → C).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(roles = "ADMIN")
class ProgramacaoAdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AlunoRepository alunoRepository;

    @Autowired
    private TreinoRepository treinoRepository;

    @Autowired
    private ProgramacaoTreinoRepository programacaoRepository;

    @Autowired
    private SerieRepository serieRepository;

    @Test
    @DisplayName("Tela do aluno mostra os treinos na ordem da sequência")
    void consultaSequencia() throws Exception {
        mockMvc.perform(get("/admin/alunos/{id}/treinos", alunoDemo().getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(stringContainsInOrder("Peito e Tríceps", "Costas e Bíceps", "Pernas")));
    }

    @Test
    @DisplayName("Associar o modelo D cria uma cópia do aluno no fim da sequência")
    void associar() throws Exception {
        Aluno aluno = alunoDemo();
        Treino d = treinoRepository.save(new Treino("Ombros e Abdômen", null, "D", Status.ATIVO, LocalDate.now()));

        mockMvc.perform(post("/admin/alunos/{id}/treinos", aluno.getId()).with(csrf())
                        .param("treinoId", d.getId().toString()))
                .andExpect(redirectedUrl("/admin/alunos/" + aluno.getId() + "/treinos"))
                .andExpect(flash().attribute("sucesso", containsString("copiado")));

        List<ProgramacaoTreino> sequencia = programacaoRepository.listarPorAluno(aluno.getId());
        assertThat(sequencia).extracting(p -> p.getTreino().getIdentificador()).containsExactly("A", "B", "C", "D");
        Treino copia = sequencia.getLast().getTreino();
        assertThat(copia.getId()).isNotEqualTo(d.getId());
        assertThat(copia.getAluno().getId()).isEqualTo(aluno.getId());
        assertThat(copia.getOrigem().getId()).isEqualTo(d.getId());
    }

    @Test
    @DisplayName("Personalizar o treino do aluno não altera o modelo")
    void personalizarNaoAfetaModelo() throws Exception {
        Aluno demo = alunoDemo();
        Treino copiaDemo = programacaoRepository.listarPorAluno(demo.getId()).getFirst().getTreino();
        Treino modelo = copiaDemo.getOrigem();
        Serie supinoDemo = serieRepository.listarPorTreino(copiaDemo.getId()).getFirst();

        mockMvc.perform(post("/admin/treinos/{t}/series/{id}", copiaDemo.getId(), supinoDemo.getId()).with(csrf())
                        .param("exercicioId", supinoDemo.getExercicio().getId().toString())
                        .param("series", "5")
                        .param("repeticoes", "8")
                        .param("pesoSugerido", "32,5")
                        .param("descansoSegundos", "90"))
                .andExpect(redirectedUrl("/admin/treinos/" + copiaDemo.getId()));

        Serie personalizada = serieRepository.findById(supinoDemo.getId()).orElseThrow();
        assertThat(personalizada.getPesoSugerido()).isEqualByComparingTo("32.5");

        Serie doModelo = serieRepository.listarPorTreino(modelo.getId()).getFirst();
        assertThat(doModelo.getId()).isNotEqualTo(supinoDemo.getId());
        assertThat(doModelo.getSeries()).isEqualTo(4);
        assertThat(doModelo.getPesoSugerido()).isEqualByComparingTo("20");
    }

    @Test
    @DisplayName("Associar sem escolher treino mostra erro")
    void associarSemTreino() throws Exception {
        Aluno aluno = alunoDemo();

        mockMvc.perform(post("/admin/alunos/{id}/treinos", aluno.getId()).with(csrf()))
                .andExpect(redirectedUrl("/admin/alunos/" + aluno.getId() + "/treinos"))
                .andExpect(flash().attribute("erro", "Selecione um treino."));
    }

    @Test
    @DisplayName("Subir o treino C o coloca antes do B")
    void subir() throws Exception {
        Aluno aluno = alunoDemo();
        ProgramacaoTreino c = programacaoRepository.listarPorAluno(aluno.getId()).get(2);

        mockMvc.perform(post("/admin/alunos/{a}/treinos/{id}/subir", aluno.getId(), c.getId()).with(csrf()))
                .andExpect(redirectedUrl("/admin/alunos/" + aluno.getId() + "/treinos"));

        assertThat(programacaoRepository.listarPorAluno(aluno.getId()))
                .extracting(p -> p.getTreino().getIdentificador()).containsExactly("A", "C", "B");
    }

    @Test
    @DisplayName("Remover treino do aluno apaga a cópia, mantém o modelo e renumera a sequência")
    void remover() throws Exception {
        Aluno aluno = alunoDemo();
        ProgramacaoTreino a = programacaoRepository.listarPorAluno(aluno.getId()).getFirst();
        Long copiaId = a.getTreino().getId();
        Long modeloId = a.getTreino().getOrigem().getId();

        mockMvc.perform(post("/admin/alunos/{a}/treinos/{id}/remover", aluno.getId(), a.getId()).with(csrf()))
                .andExpect(redirectedUrl("/admin/alunos/" + aluno.getId() + "/treinos"));

        assertThat(programacaoRepository.listarPorAluno(aluno.getId()))
                .extracting(ProgramacaoTreino::getOrdem).containsExactly(1, 2);
        assertThat(treinoRepository.existsById(copiaId)).isFalse();
        assertThat(serieRepository.listarPorTreino(copiaId)).isEmpty();
        assertThat(treinoRepository.existsById(modeloId)).isTrue();
    }

    @Test
    @DisplayName("Item da programação não pode ser alterado pela URL de outro aluno")
    void programacaoDeOutroAluno() throws Exception {
        Aluno demo = alunoDemo();
        ProgramacaoTreino doDemo = programacaoRepository.listarPorAluno(demo.getId()).getFirst();
        Long outroAlunoId = demo.getId() + 999;

        mockMvc.perform(post("/admin/alunos/{a}/treinos/{id}/remover", outroAlunoId, doDemo.getId()).with(csrf()))
                .andExpect(status().isNotFound());

        assertThat(programacaoRepository.existsById(doDemo.getId())).isTrue();
    }

    private Aluno alunoDemo() {
        return alunoRepository.findByUsuarioUsername("aluno").orElseThrow();
    }
}
