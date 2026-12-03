package com.bml.academia.controller.admin;

import com.bml.academia.entity.Exercicio;
import com.bml.academia.enums.GrupoMuscular;
import com.bml.academia.enums.TipoExercicio;
import com.bml.academia.repository.ExercicioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Testes de integração das telas de exercícios.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(roles = "ADMIN")
class ExercicioAdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ExercicioRepository exercicioRepository;

    @Test
    @DisplayName("Listagem exibe os exercícios iniciais com a imagem padrão")
    void listagemExibeExerciciosIniciais() throws Exception {
        mockMvc.perform(get("/admin/exercicios").param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/exercicios/lista"))
                .andExpect(content().string(containsString("Supino reto")))
                .andExpect(content().string(containsString("Tríceps corda")))
                .andExpect(content().string(containsString("/images/default/exercicio-default.svg")));
    }

    @Test
    @DisplayName("Pesquisa por nome ignora maiúsculas e minúsculas")
    void pesquisaPorNome() throws Exception {
        mockMvc.perform(get("/admin/exercicios").param("termo", "ROSCA"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Rosca direta")))
                .andExpect(content().string(not(containsString("Supino reto"))));
    }

    @Test
    @DisplayName("Filtro por grupo muscular exibe apenas o grupo selecionado")
    void filtroPorGrupo() throws Exception {
        mockMvc.perform(get("/admin/exercicios").param("grupo", "PERNAS"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Leg press")))
                .andExpect(content().string(containsString("Agachamento livre")))
                .andExpect(content().string(not(containsString("Puxada frontal"))));
    }

    @Test
    @DisplayName("Cadastro válido com GIF local salva e redireciona")
    void cadastroValido() throws Exception {
        mockMvc.perform(formulario().param("imagemUrl", "/images/exercicios/desenvolvimento.gif"))
                .andExpect(redirectedUrl("/admin/exercicios"))
                .andExpect(flash().attribute("sucesso", "Exercício cadastrado com sucesso."));

        assertThat(exercicioRepository.existsByNomeIgnoreCase("Desenvolvimento com halteres")).isTrue();
    }

    @Test
    @DisplayName("Endereço de imagem com esquema perigoso é rejeitado")
    void imagemComEsquemaPerigoso() throws Exception {
        mockMvc.perform(formulario().param("imagemUrl", "javascript:alert(1)"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/exercicios/form"))
                .andExpect(model().attributeHasFieldErrors("exercicio", "imagemUrl"));
    }

    @Test
    @DisplayName("Caminho local com '..' é rejeitado")
    void imagemComPathTraversal() throws Exception {
        mockMvc.perform(formulario().param("imagemUrl", "/images/../application.properties"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("exercicio", "imagemUrl"));
    }

    @Test
    @DisplayName("Nome duplicado reexibe o formulário com erro no campo")
    void nomeDuplicado() throws Exception {
        mockMvc.perform(formulario("supino RETO"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("exercicio", "nome"));
    }

    @Test
    @DisplayName("Excluir remove o exercício sem uso e exibe mensagem")
    void excluir() throws Exception {
        Exercicio novo = exercicioRepository.save(new Exercicio("Prancha", null,
                GrupoMuscular.ABDOMEN, TipoExercicio.PESO_CORPORAL, null));

        mockMvc.perform(post("/admin/exercicios/{id}/excluir", novo.getId()).with(csrf()))
                .andExpect(redirectedUrl("/admin/exercicios"))
                .andExpect(flash().attribute("sucesso", "Exercício excluído com sucesso."));

        assertThat(exercicioRepository.existsById(novo.getId())).isFalse();
    }

    @Test
    @DisplayName("Excluir exercício usado em treino é bloqueado com mensagem")
    void excluirEmUso() throws Exception {
        Exercicio supino = exercicioRepository.findByNomeIgnoreCase("Supino reto").orElseThrow();

        mockMvc.perform(post("/admin/exercicios/{id}/excluir", supino.getId()).with(csrf()))
                .andExpect(redirectedUrl("/admin/exercicios"))
                .andExpect(flash().attribute("erro", containsString("faz parte de algum treino")));

        assertThat(exercicioRepository.existsById(supino.getId())).isTrue();
    }

    @Test
    @DisplayName("Editar exercício inexistente retorna 404")
    void editarInexistente() throws Exception {
        mockMvc.perform(get("/admin/exercicios/999999/editar"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "ALUNO")
    @DisplayName("Aluno não acessa o catálogo administrativo")
    void alunoNaoAcessa() throws Exception {
        mockMvc.perform(get("/admin/exercicios")).andExpect(status().isForbidden());
    }

    private MockHttpServletRequestBuilder formulario() {
        return formulario("Desenvolvimento com halteres");
    }

    /** Monta o POST do formulário (param() acumula valores, por isso o nome é parâmetro). */
    private MockHttpServletRequestBuilder formulario(String nome) {
        return post("/admin/exercicios").with(csrf())
                .param("nome", nome)
                .param("descricao", "Sentado, empurre os halteres acima da cabeça.")
                .param("grupoMuscular", "OMBROS")
                .param("tipo", "MUSCULACAO");
    }
}
