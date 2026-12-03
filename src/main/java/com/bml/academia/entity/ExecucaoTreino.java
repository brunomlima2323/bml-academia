package com.bml.academia.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Uma sessão de treino do aluno: começa quando ele marca o primeiro exercício
 * e termina quando ele finaliza o treino (Etapa 8).
 *
 * Guarda o identificador e o nome do treino (cópia) para o histórico continuar legível
 * mesmo que o treino seja removido do aluno depois; nesse caso {@code treino} fica nulo.
 */
@Entity
@Table(name = "execucao_treino", indexes = @Index(name = "ix_execucao_aluno", columnList = "aluno_id, concluida_em"))
public class ExecucaoTreino {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "aluno_id", nullable = false, updatable = false)
    private Aluno aluno;

    /** Treino executado; nulo se ele foi removido do aluno depois. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "treino_id")
    private Treino treino;

    @Column(name = "treino_identificador", nullable = false, length = 3, updatable = false)
    private String treinoIdentificador;

    @Column(name = "treino_nome", nullable = false, length = 100, updatable = false)
    private String treinoNome;

    @Column(name = "iniciada_em", nullable = false, updatable = false)
    private LocalDateTime iniciadaEm;

    /** Nulo enquanto o treino está em andamento. */
    @Column(name = "concluida_em")
    private LocalDateTime concluidaEm;

    /** Quantos exercícios o treino tinha ao ser finalizado (para o histórico: "4 de 5"). */
    @Column(name = "total_exercicios")
    private Integer totalExercicios;

    /** Construtor exigido pelo JPA. */
    protected ExecucaoTreino() {
    }

    public ExecucaoTreino(Aluno aluno, Treino treino, LocalDateTime iniciadaEm) {
        this.aluno = aluno;
        this.treino = treino;
        this.treinoIdentificador = treino.getIdentificador();
        this.treinoNome = treino.getNome();
        this.iniciadaEm = iniciadaEm;
    }

    public boolean isEmAndamento() {
        return concluidaEm == null;
    }

    /** Finaliza a sessão, guardando quantos exercícios o treino tinha naquele momento. */
    public void concluir(LocalDateTime quando, int totalExercicios) {
        this.concluidaEm = quando;
        this.totalExercicios = totalExercicios;
    }

    /** O treino foi removido do aluno: a sessão continua no histórico com o nome guardado. */
    public void desvincularTreino() {
        this.treino = null;
    }

    public Long getId() {
        return id;
    }

    public Aluno getAluno() {
        return aluno;
    }

    public Treino getTreino() {
        return treino;
    }

    public String getTreinoIdentificador() {
        return treinoIdentificador;
    }

    public String getTreinoNome() {
        return treinoNome;
    }

    public LocalDateTime getIniciadaEm() {
        return iniciadaEm;
    }

    public LocalDateTime getConcluidaEm() {
        return concluidaEm;
    }

    public Integer getTotalExercicios() {
        return totalExercicios;
    }
}
