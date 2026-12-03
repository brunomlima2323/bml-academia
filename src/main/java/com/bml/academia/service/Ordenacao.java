package com.bml.academia.service;

import com.bml.academia.entity.Ordenavel;

import java.util.Collections;
import java.util.List;

/**
 * Regra única de reordenação usada pelos exercícios do treino e pelos treinos do aluno.
 * Trabalha sobre a lista já ordenada; as entidades alteradas são gravadas pelo dirty checking.
 */
final class Ordenacao {

    private Ordenacao() {
    }

    /** Renumera a lista em sequência: 1, 2, 3... (elimina buracos após remoções). */
    static void renumerar(List<? extends Ordenavel> itens) {
        for (int i = 0; i < itens.size(); i++) {
            itens.get(i).definirOrdem(i + 1);
        }
    }

    /**
     * Troca o item de lugar com o vizinho (deslocamento -1 = sobe, +1 = desce).
     * Nas pontas não faz nada (o primeiro não sobe, o último não desce).
     *
     * @param itens lista mutável, na ordem atual
     */
    static void mover(List<? extends Ordenavel> itens, int indice, int deslocamento) {
        int destino = indice + deslocamento;
        if (destino < 0 || destino >= itens.size()) {
            return;
        }
        Collections.swap(itens, indice, destino);
        renumerar(itens);
    }
}
