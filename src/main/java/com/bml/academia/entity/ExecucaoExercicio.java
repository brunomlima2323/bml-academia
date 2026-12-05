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
import java.time.LocalDateTime;

/**
 * Exercício marcado como concluído dentro de uma sessão (ExecucaoTreino).
 *
 * Guarda uma FOTO do que estava prescrito no momento (séries, repetições e peso):
 * se o admin editar o treino depois, o histórico do aluno não muda.
 * {@code serie} fica nula se a série for removida do treino; a foto continua valendo.
 */
@Entity
@Table(name = "execucao_exercicio", uniqueConstraints = @UniqueConstraint(
        name = "uk_execucao_serie", columnNames = {"execucao_id", "serie_id"}))
public class ExecucaoExercicio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "execucao_id", nullable = false, updatable = false)
    private ExecucaoTreino execucao;

    /** Série que foi marcada; nula se ela for removida do treino depois. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "serie_id")
    private Serie serie;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exercicio_id", nullable = false, updatable = false)
    private Exercicio exercicio;

    // ---- foto da prescrição no momento da marcação
    @Column(nullable = false, updatable = false)
    private int series;

    @Column(nullable = false, updatable = false)
    private int repeticoes;

    /** Única parte da foto que pode mudar: o aluno corrige a carga do exercício que já marcou hoje. */
    @Column(name = "peso_sugerido", precision = 6, scale = 2)
    private BigDecimal pesoSugerido;

    @Column(name = "concluido_em", nullable = false, updatable = false)
    private LocalDateTime concluidoEm;

    /** Construtor exigido pelo JPA. */
    protected ExecucaoExercicio() {
    }

    public ExecucaoExercicio(ExecucaoTreino execucao, Serie serie, LocalDateTime concluidoEm) {
        this.execucao = execucao;
        this.serie = serie;
        this.exercicio = serie.getExercicio();
        this.series = serie.getSeries();
        this.repeticoes = serie.getRepeticoes();
        this.pesoSugerido = serie.getPesoSugerido();
        this.concluidoEm = concluidoEm;
    }

    /** O aluno ajustou a carga com o exercício já marcado: o histórico de hoje fica com a carga usada. */
    public void corrigirPeso(BigDecimal pesoSugerido) {
        this.pesoSugerido = pesoSugerido;
    }

    /** A série foi removida do treino: o registro continua com a foto da prescrição. */
    public void desvincularSerie() {
        this.serie = null;
    }

    public Long getId() {
        return id;
    }

    public ExecucaoTreino getExecucao() {
        return execucao;
    }

    public Serie getSerie() {
        return serie;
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

    public LocalDateTime getConcluidoEm() {
        return concluidoEm;
    }
}
