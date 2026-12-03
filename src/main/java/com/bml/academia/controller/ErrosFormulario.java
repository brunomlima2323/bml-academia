package com.bml.academia.controller;

import com.bml.academia.exception.RegraNegocioException;
import org.springframework.validation.BindingResult;

/**
 * Apoio aos controllers: converte uma {@link RegraNegocioException} em erro do formulário,
 * para que a mensagem apareça junto ao campo (ou no topo, quando for um erro geral).
 */
public final class ErrosFormulario {

    private ErrosFormulario() {
    }

    public static void registrar(BindingResult result, RegraNegocioException e) {
        if (e.getCampo() != null) {
            result.rejectValue(e.getCampo(), "negocio", e.getMessage());
        } else {
            result.reject("negocio", e.getMessage());
        }
    }
}
