package com.bml.academia.controller;

import com.bml.academia.service.ExercicioImagemResolver;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Atributos disponíveis em todas as views.
 * (O Thymeleaf 3.1 não permite acessar beans dentro de URLs @{...} e parâmetros de
 * fragmentos, por isso valores de configuração usados nesses pontos chegam pelo model.)
 */
@ControllerAdvice
public class AtributosGlobaisAdvice {

    private final ExercicioImagemResolver imagemResolver;

    public AtributosGlobaisAdvice(ExercicioImagemResolver imagemResolver) {
        this.imagemResolver = imagemResolver;
    }

    /** Imagem usada como fallback quando o GIF de um exercício não carrega. */
    @ModelAttribute("imagemPadraoExercicio")
    public String imagemPadraoExercicio() {
        return imagemResolver.getImagemPadrao();
    }
}
