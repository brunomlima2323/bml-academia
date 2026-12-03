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

/**
 * Associação aluno ↔ treino com a posição do treino na sequência do aluno.
 * Substitui uma tabela N:N simples: além de dizer QUAIS treinos o aluno tem,
 * diz em que ORDEM ele os executa (A → B → C → A...). O rodízio é calculado
 * a partir desta ordem na Etapa 8.
 */
@Entity
@Table(name = "programacao_treino", uniqueConstraints = @UniqueConstraint(
        name = "uk_programacao_aluno_treino", columnNames = {"aluno_id", "treino_id"}))
public class ProgramacaoTreino implements Ordenavel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "aluno_id", nullable = false)
    private Aluno aluno;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "treino_id", nullable = false)
    private Treino treino;

    @Column(nullable = false)
    private int ordem;

    /** Construtor exigido pelo JPA. */
    protected ProgramacaoTreino() {
    }

    public ProgramacaoTreino(Aluno aluno, Treino treino, int ordem) {
        this.aluno = aluno;
        this.treino = treino;
        this.ordem = ordem;
    }

    @Override
    public void definirOrdem(int ordem) {
        this.ordem = ordem;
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

    @Override
    public int getOrdem() {
        return ordem;
    }
}
