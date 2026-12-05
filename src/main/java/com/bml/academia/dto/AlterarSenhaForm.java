package com.bml.academia.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Formulário "Alterar minha senha" (admin ou aluno, sempre a própria senha).
 * Herda a nova senha e a confirmação de {@link RedefinirSenhaForm} e exige também a senha atual.
 */
public class AlterarSenhaForm extends RedefinirSenhaForm {

    @NotBlank(message = "Informe a sua senha atual.")
    private String senhaAtual;

    public String getSenhaAtual() {
        return senhaAtual;
    }

    public void setSenhaAtual(String senhaAtual) {
        this.senhaAtual = senhaAtual;
    }
}
