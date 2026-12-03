package com.bml.academia.controller.admin;

import com.bml.academia.entity.Aluno;
import com.bml.academia.repository.AlunoRepository;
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

import java.time.LocalDate;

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
 * Testes de integração das telas de alunos (controller + service + banco em memória).
 * Cada teste roda em transação com rollback, sem afetar os demais.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(roles = "ADMIN")
class AlunoAdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AlunoRepository alunoRepository;

    @Test
    @DisplayName("Listagem exibe o aluno de demonstração")
    void listagemExibeAlunoDemonstracao() throws Exception {
        mockMvc.perform(get("/admin/alunos"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/alunos/lista"))
                .andExpect(content().string(containsString("Aluno Demonstração")));
    }

    @Test
    @DisplayName("Filtro sem resultados exibe mensagem amigável")
    void filtroSemResultados() throws Exception {
        mockMvc.perform(get("/admin/alunos").param("termo", "nao-existe-ninguem"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nenhum aluno encontrado.")));
    }

    @Test
    @DisplayName("Formulário de novo aluno é exibido")
    void formularioNovo() throws Exception {
        mockMvc.perform(get("/admin/alunos/novo"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/alunos/form"));
    }

    @Test
    @DisplayName("Cadastro válido salva o aluno e volta para a listagem com mensagem de sucesso")
    void cadastroValido() throws Exception {
        mockMvc.perform(formularioCadastro())
                .andExpect(redirectedUrl("/admin/alunos"))
                .andExpect(flash().attribute("sucesso", "Aluno cadastrado com sucesso."));

        assertThat(alunoRepository.existsByCpf("11144477735")).isTrue();
    }

    @Test
    @DisplayName("CPF é opcional: dois alunos sem CPF podem ser cadastrados")
    void cadastroSemCpf() throws Exception {
        mockMvc.perform(formularioCadastro("", "maria@exemplo.com", "maria"))
                .andExpect(redirectedUrl("/admin/alunos"));
        mockMvc.perform(formularioCadastro("   ", "jose@exemplo.com", "jose"))
                .andExpect(redirectedUrl("/admin/alunos"));

        Aluno maria = alunoRepository.findByUsuarioUsername("maria").orElseThrow();
        assertThat(maria.getCpf()).isNull();
        assertThat(alunoRepository.findByUsuarioUsername("jose").orElseThrow().getCpf()).isNull();

        mockMvc.perform(get("/admin/alunos").param("termo", "Maria"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("—")));
    }

    @Test
    @DisplayName("CPF inválido reexibe o formulário com erro no campo")
    void cadastroCpfInvalido() throws Exception {
        mockMvc.perform(formularioCadastro("123.456.789-00", "maria@exemplo.com", "maria"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/alunos/form"))
                .andExpect(model().attributeHasFieldErrors("aluno", "cpf"));
    }

    @Test
    @DisplayName("Usuário de acesso já existente reexibe o formulário com erro no campo")
    void cadastroUsernameDuplicado() throws Exception {
        mockMvc.perform(formularioCadastro().param("username", "aluno"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("aluno", "username"));
    }

    @Test
    @DisplayName("Senha e confirmação diferentes são rejeitadas")
    void cadastroSenhasDiferentes() throws Exception {
        mockMvc.perform(formularioCadastro().param("confirmacaoSenha", "outra-senha"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("aluno", "senhaConfirmada"));
    }

    @Test
    @DisplayName("Editar aluno inexistente retorna 404")
    void editarInexistente() throws Exception {
        mockMvc.perform(get("/admin/alunos/999999/editar"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));
    }

    @Test
    @DisplayName("Desativar aluno bloqueia o usuário de acesso")
    void desativarBloqueiaUsuario() throws Exception {
        Aluno demo = alunoRepository.findAll().getFirst();

        mockMvc.perform(post("/admin/alunos/{id}/desativar", demo.getId()).with(csrf()))
                .andExpect(redirectedUrl("/admin/alunos"));

        Aluno atualizado = alunoRepository.findComUsuarioById(demo.getId()).orElseThrow();
        assertThat(atualizado.isAtivo()).isFalse();
        assertThat(atualizado.getUsuario().isAtivo()).isFalse();
    }

    private MockHttpServletRequestBuilder formularioCadastro() {
        return formularioCadastro("111.444.777-35", "maria@exemplo.com", "maria");
    }

    /** param() acumula valores, por isso os campos que variam entre os testes são parâmetros. */
    private MockHttpServletRequestBuilder formularioCadastro(String cpf, String email, String username) {
        return post("/admin/alunos").with(csrf())
                .param("nome", "Maria Teste")
                .param("cpf", cpf)
                .param("dataNascimento", "1992-03-20")
                .param("email", email)
                .param("telefone", "(21) 97777-6666")
                .param("dataMatricula", LocalDate.now().toString())
                .param("username", username)
                .param("senha", "senha123")
                .param("confirmacaoSenha", "senha123");
    }
}
