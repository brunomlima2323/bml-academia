package com.bml.academia.controller;

import com.bml.academia.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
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
 * Testes de integração de "Alterar minha senha" (usuários da carga inicial: admin/admin123 e aluno/aluno123).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MinhaSenhaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    @WithMockUser(username = "aluno", roles = "ALUNO")
    @DisplayName("Aluno altera a própria senha e volta ao painel")
    void alunoAlteraPropriaSenha() throws Exception {
        mockMvc.perform(get("/aluno/minha-senha"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("autocomplete=\"current-password\"")));

        mockMvc.perform(formulario("/aluno/minha-senha", "aluno123", "nova-senha-1", "nova-senha-1"))
                .andExpect(redirectedUrl("/aluno"))
                .andExpect(flash().attribute("sucesso", containsString("Senha alterada")));

        assertThat(passwordEncoder.matches("nova-senha-1", senhaDe("aluno"))).isTrue();
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    @DisplayName("Admin altera a própria senha")
    void adminAlteraPropriaSenha() throws Exception {
        mockMvc.perform(get("/admin/minha-senha"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Alterar minha senha")));

        mockMvc.perform(formulario("/admin/minha-senha", "admin123", "admin-nova-1", "admin-nova-1"))
                .andExpect(redirectedUrl("/admin"));

        assertThat(passwordEncoder.matches("admin-nova-1", senhaDe("admin"))).isTrue();
    }

    @Test
    @WithMockUser(username = "aluno", roles = "ALUNO")
    @DisplayName("Senha atual errada: o formulário volta com o erro e nada muda")
    void senhaAtualErrada() throws Exception {
        mockMvc.perform(formulario("/aluno/minha-senha", "errada", "nova-senha-1", "nova-senha-1"))
                .andExpect(status().isOk())
                .andExpect(view().name("aluno/minha-senha"))
                .andExpect(model().attributeHasFieldErrors("senhaForm", "senhaAtual"))
                .andExpect(content().string(containsString("A senha atual está incorreta.")));

        assertThat(passwordEncoder.matches("aluno123", senhaDe("aluno"))).isTrue();
    }

    @Test
    @WithMockUser(username = "aluno", roles = "ALUNO")
    @DisplayName("Confirmação diferente e senha curta são recusadas")
    void validacoes() throws Exception {
        mockMvc.perform(formulario("/aluno/minha-senha", "aluno123", "nova-senha-1", "outra-coisa"))
                .andExpect(model().attributeHasFieldErrors("senhaForm", "senhaConfirmada"));
        mockMvc.perform(formulario("/aluno/minha-senha", "aluno123", "123", "123"))
                .andExpect(model().attributeHasFieldErrors("senhaForm", "novaSenha"));

        assertThat(passwordEncoder.matches("aluno123", senhaDe("aluno"))).isTrue();
    }

    @Test
    @WithMockUser(username = "aluno", roles = "ALUNO")
    @DisplayName("Aluno não acessa a tela do admin (e não há como alterar a senha de outra pessoa)")
    void alunoNaoAcessaTelaDoAdmin() throws Exception {
        mockMvc.perform(get("/admin/minha-senha")).andExpect(status().isForbidden());
        mockMvc.perform(formulario("/admin/minha-senha", "aluno123", "nova-senha-1", "nova-senha-1"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/admin/alunos/1/senha").with(csrf())
                        .param("novaSenha", "nova-senha-1").param("confirmacaoSenha", "nova-senha-1"))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------ apoio

    private static MockHttpServletRequestBuilder formulario(String url, String atual, String nova, String confirmacao) {
        return post(url).with(csrf())
                .param("senhaAtual", atual)
                .param("novaSenha", nova)
                .param("confirmacaoSenha", confirmacao);
    }

    private String senhaDe(String username) {
        return usuarioRepository.findByUsername(username).orElseThrow().getSenha();
    }
}
