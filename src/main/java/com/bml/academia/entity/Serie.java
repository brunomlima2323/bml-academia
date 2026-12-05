package com.bml.academia.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;

/**
 * Configuração de um exercício dentro de um treino (a "prescrição" do administrador):
 * séries, repetições, peso sugerido, descanso, ordem e observações.
 *
 * É apenas configuração. O que o aluno executa fica em ExecucaoTreino/ExecucaoExercicio
 * (Etapa 8), que guardam uma cópia desses valores para o histórico não mudar
 * quando o treino for editado.
 */
@Entity
@Table(name = "serie", uniqueConstraints = @UniqueConstraint(
        name = "uk_serie_treino_exercicio", columnNames = {"treino_id", "exercicio_id"}))
public class Serie implements Ordenavel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "treino_id", nullable = false)
    private Treino treino;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exercicio_id", nullable = false)
    private Exercicio exercicio;

    @Column(nullable = false)
    private int series;

    @Column(nullable = false)
    private int repeticoes;

    /** Em kg. Nulo quando não se aplica (peso corporal, cardio...). */
    @Column(name = "peso_sugerido", precision = 6, scale = 2)
    private BigDecimal pesoSugerido;

    @Column(name = "descanso_segundos")
    private Integer descansoSegundos;

    /** Posição de execução dentro do treino (1, 2, 3...). */
    @Column(nullable = false)
    private int ordem;

    @Column(length = 500)
    private String observacoes;

    /** Construtor exigido pelo JPA. */
    protected Serie() {
    }

    public Serie(Treino treino, Exercicio exercicio, int series, int repeticoes, BigDecimal pesoSugerido,
                 Integer descansoSegundos, String observacoes, int ordem) {
        this.treino = treino;
        atualizar(exercicio, series, repeticoes, pesoSugerido, descansoSegundos, observacoes);
        this.ordem = ordem;
    }

    public void atualizar(Exercicio exercicio, int series, int repeticoes, BigDecimal pesoSugerido,
                          Integer descansoSegundos, String observacoes) {
        this.exercicio = exercicio;
        this.series = series;
        this.repeticoes = repeticoes;
        this.pesoSugerido = pesoSugerido;
        this.descansoSegundos = descansoSegundos;
        this.observacoes = observacoes;
    }

    /** Carga ajustada pelo próprio aluno (só nas cópias de treino dele). Nula = sem carga. */
    public void ajustarPeso(BigDecimal pesoSugerido) {
        this.pesoSugerido = pesoSugerido;
    }

    /** Cópia desta série (mesmos valores e posição) para outro treino. */
    public Serie copiarPara(Treino destino) {
        return new Serie(destino, exercicio, series, repeticoes, pesoSugerido, descansoSegundos, observacoes, ordem);
    }

    @Override
    public void definirOrdem(int ordem) {
        this.ordem = ordem;
    }

    public Long getId() {
        return id;
    }

    public Treino getTreino() {
        return treino;
    }

    public Exercicio getExercicio() {
        return exercicio;
    }

    public int getSeries() {
        return series;
    }

    public int getRepeticoes() {
        return repeticoes;
    }

    public BigDecimal getPesoSugerido() {
        return pesoSugerido;
    }

    public Integer getDescansoSegundos() {
        return descansoSegundos;
    }

    @Override
    public int getOrdem() {
        return ordem;
    }

    public String getObservacoes() {
        return observacoes;
    }
}
