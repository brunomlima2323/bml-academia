package com.bml.academia.service;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Ponto ÚNICO de decisão sobre qual imagem exibir para um exercício.
 * Usado pelo mapper (DTOs), pelo formulário de exercício (pré-visualização) e pelo
 * AtributosGlobaisAdvice (fallback nos templates), evitando que a regra da imagem
 * padrão se espalhe pelo código.
 */
@Component
public class ExercicioImagemResolver {

    /** Imagem exibida quando o exercício não possui demonstração cadastrada. */
    public static final String IMAGEM_PADRAO = "/images/default/exercicio-default.svg";

    /** Retorna a imagem cadastrada ou, se não houver, a imagem padrão. */
    public String resolver(String imagemUrl) {
        return possuiImagem(imagemUrl) ? imagemUrl.trim() : IMAGEM_PADRAO;
    }

    public boolean possuiImagem(String imagemUrl) {
        return StringUtils.hasText(imagemUrl);
    }

    /** Exposto para os templates (fallback quando a imagem cadastrada não carrega). */
    public String getImagemPadrao() {
        return IMAGEM_PADRAO;
    }
}
