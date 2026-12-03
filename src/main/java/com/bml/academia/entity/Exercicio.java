package com.bml.academia.entity;

import com.bml.academia.enums.GrupoMuscular;
import com.bml.academia.enums.TipoExercicio;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Exercício do catálogo da academia.
 * Não conhece os treinos em que é usado: o vínculo fica na entidade Serie (Etapa 5).
 */
@Entity
@Table(name = "exercicio")
public class Exercicio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String nome;

    @Column(length = 1000)
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(name = "grupo_muscular", nullable = false, length = 20)
    private GrupoMuscular grupoMuscular;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoExercicio tipo;

    /**
     * Caminho local (ex.: /images/exercicios/supino-reto.gif) ou URL externa do GIF.
     * Nulo quando não há demonstração: a imagem padrão é resolvida pelo ExercicioImagemResolver.
     */
    @Column(name = "imagem_url", length = 500)
    private String imagemUrl;

    /** Construtor exigido pelo JPA. */
    protected Exercicio() {
    }

    public Exercicio(String nome, String descricao, GrupoMuscular grupoMuscular,
                     TipoExercicio tipo, String imagemUrl) {
        atualizar(nome, descricao, grupoMuscular, tipo, imagemUrl);
    }

    public void atualizar(String nome, String descricao, GrupoMuscular grupoMuscular,
                          TipoExercicio tipo, String imagemUrl) {
        this.nome = nome;
        this.descricao = descricao;
        this.grupoMuscular = grupoMuscular;
        this.tipo = tipo;
        this.imagemUrl = imagemUrl;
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

    public GrupoMuscular getGrupoMuscular() {
        return grupoMuscular;
    }

    public TipoExercicio getTipo() {
        return tipo;
    }

    public String getImagemUrl() {
        return imagemUrl;
    }
}
