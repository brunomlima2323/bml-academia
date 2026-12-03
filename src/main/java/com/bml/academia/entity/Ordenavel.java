package com.bml.academia.entity;

/**
 * Item que ocupa uma posição numa sequência (1, 2, 3...).
 * Implementado por Serie (ordem dos exercícios no treino) e
 * ProgramacaoTreino (ordem dos treinos do aluno), que são reordenados pela mesma regra.
 */
public interface Ordenavel {

    int getOrdem();

    void definirOrdem(int ordem);
}
