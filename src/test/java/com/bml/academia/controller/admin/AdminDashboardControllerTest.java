package com.bml.academia.controller.admin;

import com.bml.academia.dto.AlunoResumoDTO;
import com.bml.academia.dto.DashboardAdminDTO;
import com.bml.academia.dto.ModeloUsoDTO;
import com.bml.academia.entity.Aluno;
import com.bml.academia.entity.ExecucaoTreino;
import com.bml.academia.entity.Treino;
import com.bml.academia.entity.Usuario;
import com.bml.academia.enums.Perfil;
import com.bml.academia.repository.AlunoRepository;
import com.bml.academia.repository.ExecucaoTreinoRepository;
import com.bml.academia.repository.ProgramacaoTreinoRepository;
import com.bml.academia.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Testes de integração do dashboard do administrador, sobre a carga inicial:
 * 1 aluno ativo (com os treinos A, B e C), 10 exercícios sem GIF e 3 modelos ativos.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(roles = "ADMIN")
class AdminDashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AlunoRepository alunoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ExecucaoTreinoRepository execucaoTreinoRepository;

    @Autowired
    private ProgramacaoTreinoRepository programacaoRepository;

    @Test
    @DisplayName("Dashboard mostra os indicadores calculados a partir da carga inicial")
    void indicadoresIniciais() throws Exception {
        DashboardAdminDTO painel = painel();

        assertThat(painel.alunosAtivos()).isEqualTo(1);
        assertThat(painel.alunosInativos()).isZero();
        assertThat(painel.exercicios()).isEqualTo(10);
        assertThat(painel.exerciciosSemImagem()).isEqualTo(10);
        assertThat(painel.modelosAtivos()).isEqualTo(3);
        assertThat(painel.totalAlunosSemTreino()).isZero();
        assertThat(painel.matriculasRecentes()).extracting(AlunoResumoDTO::nome).containsExactly("Aluno Demonstração");
        assertThat(painel.modelosMaisUsados()).extracting(ModeloUsoDTO::alunos).containsOnly(1L);
        assertThat(painel.modelosMaisUsados()).extracting(ModeloUsoDTO::identificador).containsExactly("A", "B", "C");
        assertThat(painel.treinosConcluidosHoje()).isZero();
        assertThat(painel.treinosConcluidos7Dias()).isZero();
    }

    @Test
    @DisplayName("Aluno ativo sem treino aparece como pendência; aluno inativo não")
    void alunosSemTreino() throws Exception {
        criarAluno("Bruno Sem Treino", "bruno", true);
        criarAluno("Carla Inativa", "carla", false);

        DashboardAdminDTO painel = painel();

        assertThat(painel.alunosAtivos()).isEqualTo(2);
        assertThat(painel.alunosInativos()).isEqualTo(1);
        assertThat(painel.totalAlunosSemTreino()).isEqualTo(1);
        assertThat(painel.alunosSemTreino()).extracting(AlunoResumoDTO::nome).containsExactly("Bruno Sem Treino");
        assertThat(painel.matriculasRecentes()).hasSize(3);
    }

    @Test
    @DisplayName("A lista de pendências mostra no máximo 5 alunos e informa o restante")
    void limiteDaLista() throws Exception {
        for (int i = 1; i <= 7; i++) {
            criarAluno("Aluno Novo " + i, "novo" + i, true);
        }

        DashboardAdminDTO painel = painel();

        assertThat(painel.totalAlunosSemTreino()).isEqualTo(7);
        assertThat(painel.alunosSemTreino()).hasSize(5);
        assertThat(painel.temMaisAlunosSemTreino()).isTrue();
        mockMvc.perform(get("/admin"))
                .andExpect(content().string(containsString("E mais 2 aluno(s).")));
    }

    @Test
    @DisplayName("A página exibe os números e o aviso de que todos os alunos têm treino")
    void paginaRenderizada() throws Exception {
        mockMvc.perform(get("/admin"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/dashboard"))
                .andExpect(content().string(containsString("id=\"indicador-exercicios\">10<")))
                .andExpect(content().string(containsString("Todos os alunos ativos têm treino.")))
                .andExpect(content().string(containsString("Peito e Tríceps")));
    }

    @Test
    @DisplayName("Treinos concluídos hoje e nos últimos 7 dias; sessões em andamento não contam")
    void treinosConcluidos() throws Exception {
        LocalDateTime agora = LocalDateTime.now();
        finalizado(agora);
        finalizado(agora.minusDays(3));
        finalizado(agora.minusDays(10));
        Aluno aluno = alunoRepository.findByUsuarioUsername("aluno").orElseThrow();
        execucaoTreinoRepository.save(new ExecucaoTreino(aluno, treinoA(), agora)); // em andamento

        DashboardAdminDTO painel = painel();

        assertThat(painel.treinosConcluidosHoje()).isEqualTo(1);
        assertThat(painel.treinosConcluidos7Dias()).isEqualTo(2);
        mockMvc.perform(get("/admin"))
                .andExpect(content().string(containsString("id=\"indicador-concluidos-hoje\">1<")));
    }

    // ------------------------------------------------------------------ apoio

    private DashboardAdminDTO painel() throws Exception {
        MvcResult resultado = mockMvc.perform(get("/admin")).andExpect(status().isOk()).andReturn();
        return (DashboardAdminDTO) resultado.getModelAndView().getModel().get("painel");
    }

    private void finalizado(LocalDateTime quando) {
        Aluno aluno = alunoRepository.findByUsuarioUsername("aluno").orElseThrow();
        ExecucaoTreino execucao = new ExecucaoTreino(aluno, treinoA(), quando.minusHours(1));
        execucao.concluir(quando, 4);
        execucaoTreinoRepository.save(execucao);
    }

    private Treino treinoA() {
        Aluno aluno = alunoRepository.findByUsuarioUsername("aluno").orElseThrow();
        return programacaoRepository.listarPorAluno(aluno.getId()).getFirst().getTreino();
    }

    private void criarAluno(String nome, String username, boolean ativo) {
        Usuario usuario = usuarioRepository.save(new Usuario(username, "hash", Perfil.ALUNO));
        Aluno aluno = new Aluno(nome, null, LocalDate.of(1990, 1, 1), username + "@exemplo.com",
                "(11) 90000-0000", LocalDate.now(), usuario);
        if (!ativo) {
            aluno.desativar();
        }
        alunoRepository.save(aluno);
    }
}
