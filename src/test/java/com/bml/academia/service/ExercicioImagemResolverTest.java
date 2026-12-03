package com.bml.academia.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class ExercicioImagemResolverTest {

    private final ExercicioImagemResolver resolver = new ExercicioImagemResolver();

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void semImagemUsaPadrao(String imagemUrl) {
        assertThat(resolver.resolver(imagemUrl)).isEqualTo(ExercicioImagemResolver.IMAGEM_PADRAO);
        assertThat(resolver.possuiImagem(imagemUrl)).isFalse();
    }

    @Test
    void imagemLocalEhMantida() {
        assertThat(resolver.resolver(" /images/exercicios/supino.gif "))
                .isEqualTo("/images/exercicios/supino.gif");
    }

    @Test
    void urlExternaEhMantida() {
        assertThat(resolver.resolver("https://exemplo.com/agachamento.gif"))
                .isEqualTo("https://exemplo.com/agachamento.gif");
        assertThat(resolver.possuiImagem("https://exemplo.com/agachamento.gif")).isTrue();
    }
}
