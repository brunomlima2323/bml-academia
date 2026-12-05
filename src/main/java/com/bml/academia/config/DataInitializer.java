package com.bml.academia.config;

import com.bml.academia.entity.Aluno;
import com.bml.academia.entity.Exercicio;
import com.bml.academia.entity.Serie;
import com.bml.academia.entity.Treino;
import com.bml.academia.entity.Usuario;
import com.bml.academia.enums.GrupoMuscular;
import com.bml.academia.enums.Perfil;
import com.bml.academia.enums.Status;
import com.bml.academia.enums.TipoExercicio;
import com.bml.academia.repository.AlunoRepository;
import com.bml.academia.repository.ExercicioRepository;
import com.bml.academia.repository.ProgramacaoTreinoRepository;
import com.bml.academia.repository.SerieRepository;
import com.bml.academia.repository.TreinoRepository;
import com.bml.academia.repository.UsuarioRepository;
import com.bml.academia.service.ProgramacaoTreinoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Dados de demonstração (aluno "aluno"/"aluno123", instrutor "instrutor"/"instrutor123",
 * exercícios e modelos A, B e C).
 * Roda SOMENTE nos profiles "dev" e "test": em produção o sistema começa vazio, só com o administrador
 * (ver {@link AdministradorInicializador}).
 * É idempotente: só cria o que ainda não existe, então pode rodar a cada inicialização.
 */
@Component
@Profile({"dev", "test"})
@Order(2)
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private static final String USERNAME_ALUNO_DEMO = "aluno";
    private static final String USERNAME_INSTRUTOR_DEMO = "instrutor";

    private final UsuarioRepository usuarioRepository;
    private final AlunoRepository alunoRepository;
    private final ExercicioRepository exercicioRepository;
    private final TreinoRepository treinoRepository;
    private final SerieRepository serieRepository;
    private final ProgramacaoTreinoRepository programacaoRepository;
    private final ProgramacaoTreinoService programacaoService;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UsuarioRepository usuarioRepository,
                           AlunoRepository alunoRepository,
                           ExercicioRepository exercicioRepository,
                           TreinoRepository treinoRepository,
                           SerieRepository serieRepository,
                           ProgramacaoTreinoRepository programacaoRepository,
                           ProgramacaoTreinoService programacaoService,
                           PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.alunoRepository = alunoRepository;
        this.exercicioRepository = exercicioRepository;
        this.treinoRepository = treinoRepository;
        this.serieRepository = serieRepository;
        this.programacaoRepository = programacaoRepository;
        this.programacaoService = programacaoService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        criarAlunoDemonstracao();
        criarInstrutorDemonstracao();
        criarExercicios();
        criarTreinos();
        programarTreinosAlunoDemonstracao();
    }

    private void criarInstrutorDemonstracao() {
        if (usuarioRepository.existsByUsername(USERNAME_INSTRUTOR_DEMO)) {
            return;
        }
        Usuario instrutor = new Usuario(USERNAME_INSTRUTOR_DEMO, passwordEncoder.encode("instrutor123"),
                Perfil.INSTRUTOR);
        instrutor.setNome("Instrutor Demonstração");
        usuarioRepository.save(instrutor);
        log.warn("Instrutor de demonstração criado com o usuário '{}'.", USERNAME_INSTRUTOR_DEMO);
    }

    /**
     * Cria o aluno de demonstração. Reaproveita o usuário "aluno" se ele já existir
     * (bancos criados na Etapa 2 possuem o usuário, mas ainda não o aluno).
     */
    private void criarAlunoDemonstracao() {
        if (alunoRepository.existsByUsuarioUsername(USERNAME_ALUNO_DEMO)) {
            return;
        }
        Usuario usuario = usuarioRepository.findByUsername(USERNAME_ALUNO_DEMO)
                .orElseGet(() -> usuarioRepository.save(
                        new Usuario(USERNAME_ALUNO_DEMO, passwordEncoder.encode("aluno123"), Perfil.ALUNO)));

        alunoRepository.save(new Aluno(
                "Aluno Demonstração",
                "52998224725",                 // CPF válido gerado para testes
                LocalDate.of(1995, 5, 10),
                "aluno.demo@exemplo.com",
                "(11) 99999-0000",
                LocalDate.now(),
                usuario));
        log.warn("Aluno de demonstração criado com o usuário '{}'. Altere a senha em produção!", USERNAME_ALUNO_DEMO);
    }

    /**
     * Catálogo inicial. Sem GIFs: todos usam a imagem padrão até o admin cadastrar a demonstração.
     * Cada exercício é criado apenas se ainda não existir um com o mesmo nome.
     */
    private void criarExercicios() {
        List<Exercicio> exercicios = List.of(
                exercicio("Supino reto", GrupoMuscular.PEITO,
                        "Deitado no banco reto, desça a barra de forma controlada até a linha do peito "
                                + "e empurre até estender os braços, sem travar os cotovelos."),
                exercicio("Supino inclinado", GrupoMuscular.PEITO,
                        "No banco inclinado (30° a 45°), desça a barra até a parte superior do peito "
                                + "e empurre de volta, mantendo as escápulas encaixadas."),
                exercicio("Crucifixo", GrupoMuscular.PEITO,
                        "Deitado no banco com halteres, abra os braços em arco com leve flexão dos "
                                + "cotovelos e retorne contraindo o peito."),
                exercicio("Agachamento livre", GrupoMuscular.PERNAS,
                        "Com a barra apoiada no trapézio, flexione quadril e joelhos até as coxas ficarem "
                                + "paralelas ao chão e suba mantendo a coluna neutra."),
                exercicio("Leg press", GrupoMuscular.PERNAS,
                        "Sentado no aparelho, empurre a plataforma estendendo os joelhos sem travá-los "
                                + "e retorne controlando o peso."),
                exercicio("Cadeira extensora", GrupoMuscular.PERNAS,
                        "Sentado na cadeira, estenda os joelhos elevando o rolo até a horizontal "
                                + "e desça devagar."),
                exercicio("Puxada frontal", GrupoMuscular.COSTAS,
                        "Na polia alta, puxe a barra até a altura do peito aproximando as escápulas "
                                + "e retorne controlando o movimento."),
                exercicio("Remada baixa", GrupoMuscular.COSTAS,
                        "Sentado na polia baixa, puxe o triângulo em direção ao abdômen mantendo "
                                + "a coluna ereta e os cotovelos próximos ao corpo."),
                exercicio("Rosca direta", GrupoMuscular.BICEPS,
                        "Em pé, segure a barra com as palmas para cima e flexione os cotovelos "
                                + "sem balançar o tronco."),
                exercicio("Tríceps corda", GrupoMuscular.TRICEPS,
                        "Na polia alta, estenda os cotovelos levando a corda para baixo e afaste "
                                + "as pontas no final do movimento.")
        );

        int criados = 0;
        for (Exercicio exercicio : exercicios) {
            if (!exercicioRepository.existsByNomeIgnoreCase(exercicio.getNome())) {
                exercicioRepository.save(exercicio);
                criados++;
            }
        }
        if (criados > 0) {
            log.info("{} exercício(s) de exemplo cadastrado(s).", criados);
        }
    }

    private static Exercicio exercicio(String nome, GrupoMuscular grupo, String descricao) {
        return new Exercicio(nome, descricao, grupo, TipoExercicio.MUSCULACAO, null);
    }

    /**
     * Modelos A, B e C com os exercícios do catálogo inicial.
     * Cada modelo só é criado se ainda não existir um com o mesmo nome;
     * exercícios que o admin já tenha excluído são ignorados.
     */
    private void criarTreinos() {
        criarTreino("A", "Peito e Tríceps", "Foco em empurrar: peitoral e tríceps.",
                serie("Supino reto", 4, 12, "20", 60),
                serie("Supino inclinado", 3, 10, "16", 60),
                serie("Crucifixo", 3, 12, "10", 45),
                serie("Tríceps corda", 3, 15, "20", 45));
        criarTreino("B", "Costas e Bíceps", "Foco em puxar: dorsais e bíceps.",
                serie("Puxada frontal", 4, 12, "40", 60),
                serie("Remada baixa", 3, 12, "35", 60),
                serie("Rosca direta", 3, 12, "15", 45));
        criarTreino("C", "Pernas", "Quadríceps, posteriores e glúteos.",
                serie("Agachamento livre", 4, 10, "30", 90),
                serie("Leg press", 4, 12, "100", 90),
                serie("Cadeira extensora", 3, 15, "30", 45));
    }

    private void criarTreino(String identificador, String nome, String descricao, SerieInicial... series) {
        if (treinoRepository.existsByAlunoIsNullAndNomeIgnoreCase(nome)) {
            return;
        }
        Treino treino = treinoRepository.save(
                new Treino(nome, descricao, identificador, Status.ATIVO, LocalDate.now()));
        int ordem = 1;
        for (SerieInicial s : series) {
            Exercicio exercicio = exercicioRepository.findByNomeIgnoreCase(s.exercicio()).orElse(null);
            if (exercicio != null) {
                serieRepository.save(new Serie(treino, exercicio, s.series(), s.repeticoes(),
                        new BigDecimal(s.peso()), s.descanso(), null, ordem++));
            }
        }
        log.info("Treino de exemplo criado: {} — {}", identificador, nome);
    }

    /** Entrega os modelos A → B → C ao aluno de demonstração (somente se ele ainda não tiver treinos). */
    private void programarTreinosAlunoDemonstracao() {
        Aluno aluno = alunoRepository.findByUsuarioUsername(USERNAME_ALUNO_DEMO).orElse(null);
        if (aluno == null || programacaoRepository.existsByAlunoId(aluno.getId())) {
            return;
        }
        for (Treino modelo : treinoRepository.findByAlunoIsNullAndStatusOrderByIdentificadorAscNomeAsc(Status.ATIVO)) {
            if (List.of("Peito e Tríceps", "Costas e Bíceps", "Pernas").contains(modelo.getNome())) {
                programacaoService.associar(aluno.getId(), modelo.getId());
            }
        }
    }

    private static SerieInicial serie(String exercicio, int series, int repeticoes, String peso, int descanso) {
        return new SerieInicial(exercicio, series, repeticoes, peso, descanso);
    }

    /** Dados de um exercício de treino da carga inicial. */
    private record SerieInicial(String exercicio, int series, int repeticoes, String peso, int descanso) {
    }
}
