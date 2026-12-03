package com.bml.academia.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Formulário usado pelo administrador para definir uma nova senha de acesso do aluno.
 */
public class RedefinirSenhaForm {

    @NotBlank(message = "Informe a nova senha.")
    @Size(min = 6, max = 72, message = "A senha deve ter entre 6 e 72 caracteres.")
    private String novaSenha;

    private String confirmacaoSenha;

    @AssertTrue(message = "A confirmação não confere com a senha.")
    public boolean isSenhaConfirmada() {
        return novaSenha == null || novaSenha.equals(confirmacaoSenha);
    }

    public String getNovaSenha() {
        return novaSenha;
    }

    public void setNovaSenha(String novaSenha) {
        this.novaSenha = novaSenha;
    }

    public String getConfirmacaoSenha() {
        return confirmacaoSenha;
    }

    public void setConfirmacaoSenha(String confirmacaoSenha) {
        this.confirmacaoSenha = confirmacaoSenha;
    }
}
