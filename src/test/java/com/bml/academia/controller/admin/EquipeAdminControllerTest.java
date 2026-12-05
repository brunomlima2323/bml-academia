package com.bml.academia.controller.admin;

import com.bml.academia.entity.Usuario;
import com.bml.academia.enums.Perfil;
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

/**
 * Testes de integração da tela "Equipe" (logado como o admin da carga inicial).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(username = "admin", roles = "ADMIN")
class EquipeAdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    @DisplayName("Lista administradores e instrutores, sem alunos")
    void lista() throws Exception {
        mockMvc.perform(get("/admin/equipe"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Instrutor Demonstração")))
                .andExpect(content().string(containsString("Administrador")))
                .andExpect(content().string(not(containsString("<code>aluno</code>"))));
    }

    @Test
    @DisplayName("Cadastra um instrutor ativo, com nome, perfil e senha em BCrypt")
    void cadastraInstrutor() throws Exception {
        mockMvc.perform(post("/admin/equipe").with(csrf())
                        .param("nome", "Carla Souza").param("username", "carla")
                        .param("perfil", "INSTRUTOR")
                        .param("senha", "senha123").param("confirmacaoSenha", "senha123"))
                .andExpect(redirectedUrl("/admin/equipe"))
                .andExpect(flash().attribute("sucesso", containsString("Instrutor cadastrado")));

        Usuario carla = usuarioRepository.findByUsername("carla").orElseThrow();
        assertThat(carla.getPerfil()).isEqualTo(Perfil.INSTRUTOR);
        assertThat(carla.getNome()).isEqualTo("Carla Souza");
        assertThat(carla.isAtivo()).isTrue();
        assertThat(passwordEncoder.matches("senha123", carla.getSenha())).isTrue();
        // O login real do instrutor (perfil e redirecionamento) é coberto no AutorizacaoTest
    }

    @Test
    @DisplayName("Cadastra outro administrador")
    void cadastraAdministrador() throws Exception {
        mockMvc.perform(post("/admin/equipe").with(csrf())
                        .param("nome", "Paulo Lima").param("username", "paulo")
                        .param("perfil", "ADMIN")
                        .param("senha", "senha123").param("confirmacaoSenha", "senha123"))
                .andExpect(redirectedUrl("/admin/equipe"));

        assertThat(usuarioRepository.findByUsername("paulo").orElseThrow().getPerfil()).isEqualTo(Perfil.ADMIN);
    }

    @Test
    @DisplayName("Usuário repetido e perfil ALUNO voltam ao formulário com erro no campo")
    void validacoes() throws Exception {
        mockMvc.perform(post("/admin/equipe").with(csrf())
                        .param("nome", "Outro").param("username", "aluno").param("perfil", "INSTRUTOR")
                        .param("senha", "senha123").param("confirmacaoSenha", "senha123"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("membro", "username"));

        mockMvc.perform(post("/admin/equipe").with(csrf())
                        .param("nome", "Outro").param("username", "outro").param("perfil", "ALUNO")
                        .param("senha", "senha123").param("confirmacaoSenha", "senha123"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("membro", "perfil"));

        assertThat(usuarioRepository.existsByUsername("outro")).isFalse();
    }

    @Test
    @DisplayName("Admin não desativa a si mesmo")
    void naoDesativaASiMesmo() throws Exception {
        Long idAdmin = usuarioRepository.findByUsername("admin").orElseThrow().getId();

        mockMvc.perform(post("/admin/equipe/{id}/desativar", idAdmin).with(csrf()))
                .andExpect(redirectedUrl("/admin/equipe"))
                .andExpect(flash().attribute("erro", containsString("próprio acesso")));

        assertThat(usuarioRepository.findByUsername("admin").orElseThrow().isAtivo()).isTrue();
    }

    @Test
    @DisplayName("Desativa e reativa um instrutor")
    void desativaEAtiva() throws Exception {
        Usuario instrutor = usuarioRepository.save(novo("bia", Perfil.INSTRUTOR));

        mockMvc.perform(post("/admin/equipe/{id}/desativar", instrutor.getId()).with(csrf()))
                .andExpect(flash().attribute("sucesso", containsString("bloqueado")));
        assertThat(usuarioRepository.findById(instrutor.getId()).orElseThrow().isAtivo()).isFalse();

        mockMvc.perform(post("/admin/equipe/{id}/ativar", instrutor.getId()).with(csrf()))
                .andExpect(redirectedUrl("/admin/equipe"));
        assertThat(usuarioRepository.findById(instrutor.getId()).orElseThrow().isAtivo()).isTrue();
    }

    @Test
    @DisplayName("Redefine a senha de um instrutor")
    void redefineSenha() throws Exception {
        Usuario instrutor = usuarioRepository.save(novo("bia", Perfil.INSTRUTOR));

        mockMvc.perform(get("/admin/equipe/{id}/senha", instrutor.getId())).andExpect(status().isOk());
        mockMvc.perform(post("/admin/equipe/{id}/senha", instrutor.getId()).with(csrf())
                        .param("novaSenha", "trocada1").param("confirmacaoSenha", "trocada1"))
                .andExpect(redirectedUrl("/admin/equipe"));

        assertThat(passwordEncoder.matches("trocada1",
                usuarioRepository.findById(instrutor.getId()).orElseThrow().getSenha())).isTrue();
    }

    @Test
    @DisplayName("Um aluno não é editado pelas telas da equipe (404)")
    void alunoNaoEhMembroDaEquipe() throws Exception {
        Long idAluno = usuarioRepository.findByUsername("aluno").orElseThrow().getId();

        mockMvc.perform(get("/admin/equipe/{id}/editar", idAluno)).andExpect(status().isNotFound());
        mockMvc.perform(post("/admin/equipe/{id}/desativar", idAluno).with(csrf()))
                .andExpect(status().isNotFound());
    }

    private Usuario novo(String username, Perfil perfil) {
        Usuario usuario = new Usuario(username, passwordEncoder.encode("senha123"), perfil);
        usuario.setNome(username);
        return usuario;
    }
}
