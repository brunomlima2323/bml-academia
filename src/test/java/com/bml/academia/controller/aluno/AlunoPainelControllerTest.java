package com.bml.academia.controller.aluno;

import com.bml.academia.entity.Aluno;
import com.bml.academia.entity.ExecucaoExercicio;
import com.bml.academia.entity.ExecucaoTreino;
import com.bml.academia.entity.ProgramacaoTreino;
import com.bml.academia.entity.Serie;
import com.bml.academia.entity.Treino;
import com.bml.academia.repository.AlunoRepository;
import com.bml.academia.repository.ExecucaoExercicioRepository;
import com.bml.academia.repository.ExecucaoTreinoRepository;
import com.bml.academia.repository.ProgramacaoTreinoRepository;
import com.bml.academia.repository.SerieRepository;
import com.bml.academia.repository.TreinoRepository;
import com.bml.academia.service.ProgramacaoTreinoService;
import com.bml.academia.service.SerieService;
import jakarta.persistence.EntityManager;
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
import static org.hamcrest.Matchers.stringContainsInOrder;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes de integração da área do aluno, com o aluno de demonstração (sequência A → B → C).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(username = "aluno", roles = "ALUNO")
class AlunoPainelControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AlunoRepository alunoRepository;

    @Autowired
    private ProgramacaoTreinoRepository programacaoRepository;

    @Autowired
    private TreinoRepository treinoRepository;

    @Autowired
    private SerieRepository serieRepository;

    @Autowired
    private ExecucaoTreinoRepository execucaoTreinoRepository;

    @Autowired
    private ExecucaoExercicioRepository execucaoExercicioRepository;

    @Autowired
    private SerieService serieService;

    @Autowired
    private ProgramacaoTreinoService programacaoService;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("Painel mostra a saudação, o treino A como treino de hoje e a sequência")
    void painel() throws Exception {
        mockMvc.perform(get("/aluno"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Olá, Aluno!")))
                .andExpect(content().string(containsString("Começar treino")))
                .andExpect(content().string(stringContainsInOrder("Minha sequência",
                        "Peito e Tríceps", "Costas e Bíceps", "Pernas")));
    }

    @Test
    @DisplayName("Tela do treino de hoje lista os exercícios com o botão de marcar")
    void treinoDeHoje() throws Exception {
        mockMvc.perform(get("/aluno/treino"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Peito e Tríceps")))
                .andExpect(content().string(containsString("Marcar como feito")));
    }

    @Test
    @DisplayName("Marcar o primeiro exercício inicia o treino e guarda a prescrição no histórico")
    void marcarIniciaSessao() throws Exception {
        Serie serie = primeiraSerie(treinoA());

        mockMvc.perform(post("/aluno/treino/series/{id}/alternar", serie.getId()).with(csrf()))
                .andExpect(redirectedUrl("/aluno/treino#serie-" + serie.getId()));

        ExecucaoTreino execucao = sessaoEmAndamento();
        assertThat(execucao.getTreinoIdentificador()).isEqualTo("A");
        ExecucaoExercicio marcado = execucaoExercicioRepository
                .findByExecucaoIdAndSerieId(execucao.getId(), serie.getId()).orElseThrow();
        assertThat(marcado.getSeries()).isEqualTo(serie.getSeries());
        assertThat(marcado.getRepeticoes()).isEqualTo(serie.getRepeticoes());

        mockMvc.perform(get("/aluno/treino"))
                .andExpect(content().string(containsString("Feito")))
                .andExpect(content().string(containsString("1 de ")));
        mockMvc.perform(get("/aluno"))
                .andExpect(content().string(containsString("Continuar treino")));
    }

    @Test
    @DisplayName("Desmarcar o único exercício marcado descarta a sessão")
    void desmarcarUltimoDescartaSessao() throws Exception {
        Serie serie = primeiraSerie(treinoA());
        alternar(serie);
        alternar(serie);

        assertThat(execucaoTreinoRepository
                .findFirstByAlunoIdAndConcluidaEmIsNullOrderByIniciadaEmDesc(alunoDemo().getId())).isEmpty();
    }

    @Test
    @DisplayName("Desmarcar um de dois exercícios mantém a sessão")
    void desmarcarUmDeDois() throws Exception {
        List<Serie> series = serieRepository.listarPorTreino(treinoA().getId());
        alternar(series.get(0));
        alternar(series.get(1));
        alternar(series.get(0));

        ExecucaoTreino execucao = sessaoEmAndamento();
        assertThat(execucaoExercicioRepository.listarSeriesMarcadas(execucao.getId()))
                .containsExactly(series.get(1).getId());
    }

    @Test
    @DisplayName("Exercício de outro treino não pode ser marcado (404)")
    void marcarSerieDeOutroTreino() throws Exception {
        Treino b = programacaoRepository.listarPorAluno(alunoDemo().getId()).get(1).getTreino();

        mockMvc.perform(post("/aluno/treino/series/{id}/alternar", primeiraSerie(b).getId()).with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Consulta de outro treino da sequência é somente leitura")
    void consultarOutroTreino() throws Exception {
        Treino b = programacaoRepository.listarPorAluno(alunoDemo().getId()).get(1).getTreino();

        mockMvc.perform(get("/aluno/treinos/{id}", b.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Costas e Bíceps")))
                .andExpect(content().string(containsString("não é o de hoje")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Marcar como feito"))));
    }

    @Test
    @DisplayName("Consultar o treino de hoje leva à tela de execução")
    void consultarTreinoAtualRedireciona() throws Exception {
        mockMvc.perform(get("/aluno/treinos/{id}", treinoA().getId()))
                .andExpect(redirectedUrl("/aluno/treino"));
    }

    @Test
    @DisplayName("Treino que não é do aluno (ex.: um modelo) resulta em 404")
    void treinoDeOutroAluno() throws Exception {
        Treino modelo = treinoRepository.findByAlunoIsNullAndStatusOrderByIdentificadorAscNomeAsc(
                com.bml.academia.enums.Status.ATIVO).getFirst();

        mockMvc.perform(get("/aluno/treinos/{id}", modelo.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Admin não acessa a área do aluno")
    @WithMockUser(roles = "ADMIN")
    void adminNaoAcessa() throws Exception {
        mockMvc.perform(get("/aluno/treino"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Aluno desativado com a sessão aberta perde o acesso na hora (403)")
    void alunoDesativadoPerdeAcesso() throws Exception {
        alunoDemo().desativar();

        mockMvc.perform(get("/aluno")).andExpect(status().isForbidden());
        mockMvc.perform(get("/aluno/treino")).andExpect(status().isForbidden());
        mockMvc.perform(get("/aluno/progresso")).andExpect(status().isForbidden());
        mockMvc.perform(post("/aluno/treino/series/{id}/alternar", primeiraSerie(treinoA()).getId()).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Remover a série ou o treino preserva o histórico já registrado")
    void remocaoPreservaHistorico() throws Exception {
        Aluno aluno = alunoDemo();
        Treino a = treinoA();
        Serie serie = primeiraSerie(a);
        alternar(serie);
        ExecucaoTreino execucao = sessaoEmAndamento();

        serieService.remover(a.getId(), serie.getId());
        entityManager.flush();
        ExecucaoExercicio registro = execucaoExercicioRepository.findAll().stream()
                .filter(e -> e.getExecucao().getId().equals(execucao.getId()))
                .findFirst().orElseThrow();
        assertThat(registro.getSerie()).isNull();
        assertThat(registro.getExercicio().getNome()).isEqualTo(serie.getExercicio().getNome());

        ProgramacaoTreino item = programacaoRepository.listarPorAluno(aluno.getId()).getFirst();
        programacaoService.remover(aluno.getId(), item.getId());
        entityManager.flush();
        entityManager.clear();
        ExecucaoTreino preservada = execucaoTreinoRepository.findById(execucao.getId()).orElseThrow();
        assertThat(preservada.getTreino()).isNull();
        assertThat(preservada.getTreinoNome()).isEqualTo("Peito e Tríceps");
    }

    @Test
    @DisplayName("Finalizar sem nenhum exercício marcado é recusado")
    void finalizarSemMarcacao() throws Exception {
        mockMvc.perform(post("/aluno/treino/finalizar").with(csrf()))
                .andExpect(redirectedUrl("/aluno/treino"))
                .andExpect(flash().attribute("erro", containsString("pelo menos um exercício")));

        mockMvc.perform(get("/aluno/treino"))
                .andExpect(content().string(containsString("Marque pelo menos um exercício para poder finalizar")));
    }

    @Test
    @DisplayName("Finalizar grava a conclusão e o treino de hoje passa a ser o B")
    void finalizarAvancaRodizio() throws Exception {
        Treino a = treinoA();
        alternar(primeiraSerie(a));
        ExecucaoTreino execucao = sessaoEmAndamento();
        int total = serieRepository.listarPorTreino(a.getId()).size();

        mockMvc.perform(get("/aluno/treino"))
                .andExpect(content().string(containsString("Finalizar treino")));
        mockMvc.perform(post("/aluno/treino/finalizar").with(csrf()))
                .andExpect(redirectedUrl("/aluno"))
                .andExpect(flash().attribute("sucesso", containsString("Treino A finalizado (1 de " + total)))
                .andExpect(flash().attribute("sucesso", containsString("Próximo: B · Costas e Bíceps")));

        ExecucaoTreino concluida = execucaoTreinoRepository.findById(execucao.getId()).orElseThrow();
        assertThat(concluida.isEmAndamento()).isFalse();
        assertThat(concluida.getTotalExercicios()).isEqualTo(total);
        mockMvc.perform(get("/aluno/treino"))
                .andExpect(content().string(containsString("Costas e Bíceps")))
                .andExpect(content().string(containsString("Marcar como feito")));
        mockMvc.perform(get("/aluno"))
                .andExpect(content().string(containsString("1 treino(s) finalizado(s)")));
    }

    @Test
    @DisplayName("Depois do C, o rodízio volta para o A")
    void rodizioVoltaAoInicio() throws Exception {
        for (int i = 0; i < 3; i++) {
            Treino atual = programacaoRepository.listarPorAluno(alunoDemo().getId()).get(i).getTreino();
            alternar(primeiraSerie(atual));
            mockMvc.perform(post("/aluno/treino/finalizar").with(csrf()))
                    .andExpect(redirectedUrl("/aluno"));
        }

        mockMvc.perform(get("/aluno/treinos/{id}", treinoA().getId()))
                .andExpect(redirectedUrl("/aluno/treino")); // A voltou a ser o treino de hoje
    }

    // ------------------------------------------------------------------ carga ajustada pelo aluno

    @Test
    @DisplayName("Aluno ajusta a própria carga: muda só a cópia dele, não o modelo")
    void ajustarCarga() throws Exception {
        Treino a = treinoA();
        Serie serie = primeiraSerie(a);
        BigDecimal pesoDoModelo = primeiraSerie(a.getOrigem()).getPesoSugerido();

        mockMvc.perform(post("/aluno/treino/series/{id}/carga", serie.getId()).with(csrf()).param("carga", "32.5"))
                .andExpect(redirectedUrl("/aluno/treino#serie-" + serie.getId()))
                .andExpect(flash().attribute("sucesso", "Carga atualizada."));

        assertThat(serieRepository.findById(serie.getId()).orElseThrow().getPesoSugerido())
                .isEqualByComparingTo("32.5");
        assertThat(primeiraSerie(a.getOrigem()).getPesoSugerido()).isEqualTo(pesoDoModelo);
        mockMvc.perform(get("/aluno/treino")).andExpect(content().string(containsString("32,5 kg")));
    }

    @Test
    @DisplayName("Exercício já marcado hoje: o registro do dia acompanha a nova carga")
    void ajustarCargaDeExercicioMarcado() throws Exception {
        Serie serie = primeiraSerie(treinoA());
        alternar(serie);

        mockMvc.perform(post("/aluno/treino/series/{id}/carga", serie.getId()).with(csrf()).param("carga", "40"))
                .andExpect(status().is3xxRedirection());

        ExecucaoExercicio feito = execucaoExercicioRepository
                .findByExecucaoIdAndSerieId(sessaoEmAndamento().getId(), serie.getId()).orElseThrow();
        assertThat(feito.getPesoSugerido()).isEqualByComparingTo("40");
    }

    @Test
    @DisplayName("Carga de outro treino da sequência volta para a consulta desse treino; vazio remove a carga")
    void ajustarCargaDeOutroTreino() throws Exception {
        Treino b = programacaoRepository.listarPorAluno(alunoDemo().getId()).get(1).getTreino();
        Serie serie = primeiraSerie(b);

        mockMvc.perform(post("/aluno/treino/series/{id}/carga", serie.getId()).with(csrf()).param("carga", ""))
                .andExpect(redirectedUrl("/aluno/treinos/" + b.getId() + "#serie-" + serie.getId()));

        assertThat(serieRepository.findById(serie.getId()).orElseThrow().getPesoSugerido()).isNull();
    }

    @Test
    @DisplayName("Carga negativa, acima do limite ou com 3 casas decimais é recusada")
    void cargaInvalida() throws Exception {
        Serie serie = primeiraSerie(treinoA());
        BigDecimal antes = serie.getPesoSugerido();

        for (String invalida : List.of("-5", "10000", "20.125")) {
            mockMvc.perform(post("/aluno/treino/series/{id}/carga", serie.getId()).with(csrf()).param("carga", invalida))
                    .andExpect(redirectedUrl("/aluno/treino#serie-" + serie.getId()))
                    .andExpect(flash().attributeExists("erro"));
        }
        assertThat(serieRepository.findById(serie.getId()).orElseThrow().getPesoSugerido()).isEqualTo(antes);
    }

    @Test
    @DisplayName("Aluno não altera a carga de um modelo da academia (404)")
    void cargaDeModeloNaoPode() throws Exception {
        Serie doModelo = primeiraSerie(treinoA().getOrigem());
        BigDecimal antes = doModelo.getPesoSugerido();

        mockMvc.perform(post("/aluno/treino/series/{id}/carga", doModelo.getId()).with(csrf()).param("carga", "99"))
                .andExpect(status().isNotFound());
        assertThat(serieRepository.findById(doModelo.getId()).orElseThrow().getPesoSugerido()).isEqualTo(antes);
    }

    // ------------------------------------------------------------------ apoio

    private void alternar(Serie serie) throws Exception {
        mockMvc.perform(post("/aluno/treino/series/{id}/alternar", serie.getId()).with(csrf()))
                .andExpect(status().is3xxRedirection());
    }

    private ExecucaoTreino sessaoEmAndamento() {
        return execucaoTreinoRepository
                .findFirstByAlunoIdAndConcluidaEmIsNullOrderByIniciadaEmDesc(alunoDemo().getId())
                .orElseThrow();
    }

    private Aluno alunoDemo() {
        return alunoRepository.findByUsuarioUsername("aluno").orElseThrow();
    }

    private Treino treinoA() {
        return programacaoRepository.listarPorAluno(alunoDemo().getId()).getFirst().getTreino();
    }

    private Serie primeiraSerie(Treino treino) {
        return serieRepository.listarPorTreino(treino.getId()).getFirst();
    }
}
