package com.bml.academia.security;

import com.bml.academia.entity.Usuario;
import com.bml.academia.enums.Perfil;
import com.bml.academia.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.logout;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes de integração das regras de autenticação e autorização.
 * Usa os usuários criados pelo DataInitializer (admin/admin123, instrutor/instrutor123 e aluno/aluno123).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AutorizacaoTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private SessoesUsuario sessoesUsuario;

    // ---------- Acesso sem login ----------

    @Test
    @DisplayName("Usuário anônimo é redirecionado para o login ao acessar área restrita")
    void anonimoRedirecionadoParaLogin() throws Exception {
        mockMvc.perform(get("/admin"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @DisplayName("Tela de login é pública")
    void telaDeLoginPublica() throws Exception {
        mockMvc.perform(get("/login")).andExpect(status().isOk());
    }

    // ---------- Autorização por perfil ----------

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("ADMIN acessa o painel administrativo")
    void adminAcessaPainelAdmin() throws Exception {
        mockMvc.perform(get("/admin")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ALUNO")
    @DisplayName("ALUNO não acessa o painel administrativo")
    void alunoNaoAcessaPainelAdmin() throws Exception {
        mockMvc.perform(get("/admin")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ALUNO")
    @DisplayName("ALUNO não acessa sub-rotas administrativas")
    void alunoNaoAcessaSubRotasAdmin() throws Exception {
        mockMvc.perform(get("/admin/alunos")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "aluno", roles = "ALUNO")
    @DisplayName("ALUNO acessa o próprio painel")
    void alunoAcessaPainelAluno() throws Exception {
        mockMvc.perform(get("/aluno")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("ADMIN não acessa o painel do aluno")
    void adminNaoAcessaPainelAluno() throws Exception {
        mockMvc.perform(get("/aluno")).andExpect(status().isForbidden());
    }

    // ---------- INSTRUTOR ----------

    @Test
    @WithMockUser(roles = "INSTRUTOR")
    @DisplayName("INSTRUTOR acessa painel, alunos, exercícios e treinos da área da equipe")
    void instrutorAcessaAreaDaEquipe() throws Exception {
        mockMvc.perform(get("/admin")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/alunos")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/alunos/novo")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/exercicios")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/treinos")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/treinos/novo")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "INSTRUTOR")
    @DisplayName("INSTRUTOR não acessa a tela Equipe nem a área do aluno")
    void instrutorNaoAcessaEquipeNemAreaDoAluno() throws Exception {
        mockMvc.perform(get("/admin/equipe")).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/equipe/novo")).andExpect(status().isForbidden());
        mockMvc.perform(post("/admin/equipe").with(csrf())
                        .param("nome", "Intruso").param("username", "intruso").param("perfil", "ADMIN")
                        .param("senha", "senha123").param("confirmacaoSenha", "senha123"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/aluno")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ALUNO")
    @DisplayName("ALUNO não acessa a tela Equipe")
    void alunoNaoAcessaEquipe() throws Exception {
        mockMvc.perform(get("/admin/equipe")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "INSTRUTOR")
    @DisplayName("Rota raiz redireciona INSTRUTOR para /admin")
    void raizRedirecionaInstrutor() throws Exception {
        mockMvc.perform(get("/")).andExpect(redirectedUrl("/admin"));
    }

    @Test
    @DisplayName("Login do instrutor autentica e redireciona para /admin")
    void loginInstrutor() throws Exception {
        mockMvc.perform(formLogin().user("instrutor").password("instrutor123"))
                .andExpect(authenticated().withRoles("INSTRUTOR"))
                .andExpect(redirectedUrl("/admin"));
    }

    @Test
    @DisplayName("Sessão encerrada pelo sistema leva de volta ao login no próximo acesso")
    void sessaoEncerradaVoltaAoLogin() throws Exception {
        MockHttpSession sessao = (MockHttpSession) mockMvc
                .perform(formLogin().user("instrutor").password("instrutor123"))
                .andReturn().getRequest().getSession(false);

        mockMvc.perform(get("/admin").session(sessao)).andExpect(status().isOk());

        sessoesUsuario.encerrar("instrutor");

        mockMvc.perform(get("/admin").session(sessao))
                .andExpect(redirectedUrl("/login?sessaoEncerrada"));
    }

    // ---------- Redirecionamento por perfil ----------

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Rota raiz redireciona ADMIN para /admin")
    void raizRedirecionaAdmin() throws Exception {
        mockMvc.perform(get("/")).andExpect(redirectedUrl("/admin"));
    }

    @Test
    @WithMockUser(roles = "ALUNO")
    @DisplayName("Rota raiz redireciona ALUNO para /aluno")
    void raizRedirecionaAluno() throws Exception {
        mockMvc.perform(get("/")).andExpect(redirectedUrl("/aluno"));
    }

    // ---------- Login / logout reais (BCrypt + banco) ----------

    @Test
    @DisplayName("Login do admin autentica e redireciona para /admin")
    void loginAdmin() throws Exception {
        mockMvc.perform(formLogin().user("admin").password("admin123"))
                .andExpect(authenticated().withRoles("ADMIN"))
                .andExpect(redirectedUrl("/admin"));
    }

    @Test
    @DisplayName("Login do aluno autentica e redireciona para /aluno")
    void loginAluno() throws Exception {
        mockMvc.perform(formLogin().user("aluno").password("aluno123"))
                .andExpect(authenticated().withRoles("ALUNO"))
                .andExpect(redirectedUrl("/aluno"));
    }

    @Test
    @DisplayName("Senha incorreta não autentica")
    void senhaIncorreta() throws Exception {
        mockMvc.perform(formLogin().user("admin").password("errada"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?erro"));
    }

    @Test
    @Transactional
    @DisplayName("Usuário inativo não consegue fazer login")
    void usuarioInativoNaoAutentica() throws Exception {
        Usuario inativo = new Usuario("inativo", passwordEncoder.encode("senha123"), Perfil.ALUNO);
        inativo.desativar();
        usuarioRepository.save(inativo);

        mockMvc.perform(formLogin().user("inativo").password("senha123"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?erro"));
    }

    @Test
    @DisplayName("Login sem token CSRF é rejeitado")
    void loginSemCsrfRejeitado() throws Exception {
        mockMvc.perform(post("/login").param("username", "admin").param("password", "admin123"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Logout encerra a sessão e volta para o login")
    void logoutRedirecionaParaLogin() throws Exception {
        mockMvc.perform(logout())
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?logout"));
    }
}
