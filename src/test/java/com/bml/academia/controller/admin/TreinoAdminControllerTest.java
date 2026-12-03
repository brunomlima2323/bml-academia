package com.bml.academia.controller.admin;

import com.bml.academia.entity.Exercicio;
import com.bml.academia.entity.Serie;
import com.bml.academia.entity.Treino;
import com.bml.academia.repository.ExercicioRepository;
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

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.stringContainsInOrder;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Testes de integração das telas de treinos e dos exercícios dentro do treino.
 * Usa os treinos A, B e C da carga inicial.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(roles = "ADMIN")
class TreinoAdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TreinoRepository treinoRepository;

    @Autowired
    private SerieRepository serieRepository;

    @Autowired
    private ExercicioRepository exercicioRepository;

    @Test
    @DisplayName("Listagem mostra os treinos iniciais ordenados pela identificação")
    void listagem() throws Exception {
        mockMvc.perform(get("/admin/treinos"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/treinos/lista"))
                .andExpect(content().string(stringContainsInOrder("Peito e Tríceps", "Costas e Bíceps", "Pernas")));
    }

    @Test
    @DisplayName("Detalhe mostra os exercícios na ordem configurada, com peso e descanso")
    void detalhe() throws Exception {
        Treino a = treino("Peito e Tríceps");

        mockMvc.perform(get("/admin/treinos/{id}", a.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(stringContainsInOrder(
                        "Supino reto", "4 × 12", "20 kg", "60 s", "Supino inclinado", "Crucifixo", "Tríceps corda")));
    }

    @Test
    @DisplayName("Cadastro de treino redireciona para o detalhe para adicionar exercícios")
    void cadastro() throws Exception {
        mockMvc.perform(post("/admin/treinos").with(csrf())
                        .param("identificador", "d")
                        .param("nome", "Ombros e Abdômen")
                        .param("status", "ATIVO"))
                .andExpect(redirectedUrlPattern("/admin/treinos/*"))
                .andExpect(flash().attribute("sucesso", containsString("adicione os exercícios")));

        assertThat(treinoRepository.existsByAlunoIsNullAndNomeIgnoreCase("ombros e abdômen")).isTrue();
    }

    @Test
    @DisplayName("Identificação inválida reexibe o formulário com erro")
    void identificacaoInvalida() throws Exception {
        mockMvc.perform(post("/admin/treinos").with(csrf())
                        .param("identificador", "A-1")
                        .param("nome", "Teste")
                        .param("status", "ATIVO"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("treinoForm", "identificador"));
    }

    @Test
    @DisplayName("Excluir modelo não afeta a cópia que o aluno já recebeu")
    void excluirModeloMantemCopia() throws Exception {
        Treino a = treino("Peito e Tríceps");
        Treino copia = copiaDoAlunoDemo(a);

        mockMvc.perform(post("/admin/treinos/{id}/excluir", a.getId()).with(csrf()))
                .andExpect(redirectedUrl("/admin/treinos"))
                .andExpect(flash().attribute("sucesso", "Treino excluído com sucesso."));

        assertThat(treinoRepository.existsById(a.getId())).isFalse();
        assertThat(treinoRepository.findById(copia.getId())).hasValueSatisfying(t -> {
            assertThat(t.getOrigem()).isNull();
            assertThat(serieRepository.listarPorTreino(t.getId())).hasSize(4);
        });
    }

    @Test
    @DisplayName("Treino de aluno não aparece entre os modelos e o detalhe indica o dono")
    void treinoDeAluno() throws Exception {
        Treino copia = copiaDoAlunoDemo(treino("Pernas"));

        mockMvc.perform(get("/admin/treinos").param("termo", "Pernas"))
                .andExpect(content().string(not(containsString("/admin/treinos/" + copia.getId() + "\""))));

        mockMvc.perform(get("/admin/treinos/{id}", copia.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Treino personalizado de")))
                .andExpect(content().string(containsString("Aluno Demonstração")));
    }

    @Test
    @DisplayName("Treino de aluno não pode ser excluído pela tela de treinos")
    void excluirTreinoDeAluno() throws Exception {
        Treino copia = copiaDoAlunoDemo(treino("Pernas"));

        mockMvc.perform(post("/admin/treinos/{id}/excluir", copia.getId()).with(csrf()))
                .andExpect(redirectedUrl("/admin/treinos/" + copia.getId()))
                .andExpect(flash().attribute("erro", containsString("treino de aluno")));

        assertThat(treinoRepository.existsById(copia.getId())).isTrue();
    }

    @Test
    @DisplayName("Adicionar exercício aceita peso com vírgula e o coloca no fim")
    void adicionarExercicio() throws Exception {
        Treino c = treino("Pernas");
        Exercicio rosca = exercicioRepository.findByNomeIgnoreCase("Rosca direta").orElseThrow();

        mockMvc.perform(post("/admin/treinos/{id}/series", c.getId()).with(csrf())
                        .param("exercicioId", rosca.getId().toString())
                        .param("series", "3")
                        .param("repeticoes", "10")
                        .param("pesoSugerido", "12,5")
                        .param("descansoSegundos", "45"))
                .andExpect(redirectedUrl("/admin/treinos/" + c.getId()));

        List<Serie> series = serieRepository.listarPorTreino(c.getId());
        Serie ultima = series.getLast();
        assertThat(ultima.getExercicio().getNome()).isEqualTo("Rosca direta");
        assertThat(ultima.getOrdem()).isEqualTo(series.size());
        assertThat(ultima.getPesoSugerido()).isEqualByComparingTo(new BigDecimal("12.5"));
    }

    @Test
    @DisplayName("Exercício repetido no treino é rejeitado no campo")
    void exercicioRepetido() throws Exception {
        Treino c = treino("Pernas");
        Exercicio leg = exercicioRepository.findByNomeIgnoreCase("Leg press").orElseThrow();

        mockMvc.perform(post("/admin/treinos/{id}/series", c.getId()).with(csrf())
                        .param("exercicioId", leg.getId().toString())
                        .param("series", "3")
                        .param("repeticoes", "10"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("serie", "exercicioId"));
    }

    @Test
    @DisplayName("Peso inválido mostra mensagem amigável")
    void pesoInvalido() throws Exception {
        Treino c = treino("Pernas");
        Exercicio rosca = exercicioRepository.findByNomeIgnoreCase("Rosca direta").orElseThrow();

        mockMvc.perform(post("/admin/treinos/{id}/series", c.getId()).with(csrf())
                        .param("exercicioId", rosca.getId().toString())
                        .param("series", "3")
                        .param("repeticoes", "10")
                        .param("pesoSugerido", "abc"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("serie", "pesoSugerido"))
                .andExpect(content().string(containsString("Informe um número válido")));
    }

    @Test
    @DisplayName("Descer move o exercício uma posição para baixo")
    void descerExercicio() throws Exception {
        Treino a = treino("Peito e Tríceps");
        Serie primeira = serieRepository.listarPorTreino(a.getId()).getFirst();

        mockMvc.perform(post("/admin/treinos/{t}/series/{id}/descer", a.getId(), primeira.getId()).with(csrf()))
                .andExpect(redirectedUrl("/admin/treinos/" + a.getId()));

        List<Serie> depois = serieRepository.listarPorTreino(a.getId());
        assertThat(depois.get(1).getId()).isEqualTo(primeira.getId());
        assertThat(depois).extracting(Serie::getOrdem).containsExactly(1, 2, 3, 4);
    }

    @Test
    @DisplayName("Remover exercício renumera os restantes")
    void removerExercicio() throws Exception {
        Treino a = treino("Peito e Tríceps");
        Serie segunda = serieRepository.listarPorTreino(a.getId()).get(1);

        mockMvc.perform(post("/admin/treinos/{t}/series/{id}/remover", a.getId(), segunda.getId()).with(csrf()))
                .andExpect(redirectedUrl("/admin/treinos/" + a.getId()));

        assertThat(serieRepository.listarPorTreino(a.getId())).extracting(Serie::getOrdem).containsExactly(1, 2, 3);
    }

    @Test
    @DisplayName("Série acessada pelo treino errado resulta em 404")
    void serieDeOutroTreino() throws Exception {
        Treino a = treino("Peito e Tríceps");
        Treino c = treino("Pernas");
        Serie deA = serieRepository.listarPorTreino(a.getId()).getFirst();

        mockMvc.perform(get("/admin/treinos/{t}/series/{id}/editar", c.getId(), deA.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "ALUNO")
    @DisplayName("Aluno não acessa a gestão de treinos")
    void alunoNaoAcessa() throws Exception {
        mockMvc.perform(get("/admin/treinos")).andExpect(status().isForbidden());
    }

    /** Modelo pelo nome (os alunos têm cópias com o mesmo nome). */
    private Treino treino(String nome) {
        return treinoRepository.findAll().stream()
                .filter(t -> t.isModelo() && t.getNome().equals(nome))
                .findFirst()
                .orElseThrow();
    }

    /** Cópia do modelo que o aluno de demonstração recebeu na carga inicial. */
    private Treino copiaDoAlunoDemo(Treino modelo) {
        return treinoRepository.listarCopias(modelo.getId()).stream()
                .filter(t -> t.getAluno().getNome().equals("Aluno Demonstração"))
                .findFirst()
                .orElseThrow();
    }
}
