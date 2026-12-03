package com.bml.academia.entity;

import com.bml.academia.enums.Status;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * Treino (ex.: "Treino A — Peito e Tríceps"). Existem dois tipos, na mesma tabela:
 * <ul>
 *   <li><b>Modelo</b> ({@code aluno} nulo): biblioteca de treinos da academia, montada pelo admin.</li>
 *   <li><b>Treino do aluno</b> ({@code aluno} preenchido): cópia de um modelo entregue a um aluno.
 *       Pode ser personalizada (exercícios, cargas...) sem afetar o modelo nem outros alunos.</li>
 * </ul>
 * O nome é único dentro de cada grupo (entre os modelos; entre os treinos de um mesmo aluno),
 * regra conferida no TreinoService. Os exercícios ficam na entidade Serie.
 */
@Entity
@Table(name = "treino")
public class Treino {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nome;

    @Column(length = 500)
    private String descricao;

    /** Identificação curta do treino: A, B, C, D... */
    @Column(nullable = false, length = 3)
    private String identificador;

    @Column(name = "data_criacao", nullable = false, updatable = false)
    private LocalDate dataCriacao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Status status = Status.ATIVO;

    /** Dono do treino. Nulo = modelo da academia. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "aluno_id", updatable = false)
    private Aluno aluno;

    /**
     * Modelo do qual este treino foi copiado (só informativo).
     * Fica nulo se o modelo for excluído: a cópia do aluno continua existindo.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "origem_id")
    private Treino origem;

    /** Construtor exigido pelo JPA. */
    protected Treino() {
    }

    /** Cria um modelo. */
    public Treino(String nome, String descricao, String identificador, Status status, LocalDate dataCriacao) {
        atualizar(nome, descricao, identificador, status);
        this.dataCriacao = dataCriacao;
    }

    /**
     * Cria o treino do aluno a partir deste modelo (somente o cabeçalho;
     * as séries são copiadas com {@link Serie#copiarPara(Treino)}).
     */
    public Treino copiarPara(Aluno dono, LocalDate hoje) {
        Treino copia = new Treino(nome, descricao, identificador, Status.ATIVO, hoje);
        copia.aluno = dono;
        copia.origem = this;
        return copia;
    }

    public void atualizar(String nome, String descricao, String identificador, Status status) {
        this.nome = nome;
        this.descricao = descricao;
        this.identificador = identificador;
        this.status = status;
    }

    /** Usado quando o modelo de origem é excluído: a cópia continua, sem referência a ele. */
    public void desvincularOrigem() {
        this.origem = null;
    }

    public boolean isAtivo() {
        return status == Status.ATIVO;
    }

    public boolean isModelo() {
        return aluno == null;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getDescricao() {
        return descricao;
    }

    public String getIdentificador() {
        return identificador;
    }

    public LocalDate getDataCriacao() {
        return dataCriacao;
    }

    public Status getStatus() {
        return status;
    }

    public Aluno getAluno() {
        return aluno;
    }

    public Treino getOrigem() {
        return origem;
    }
}
