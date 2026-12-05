package com.bml.academia.dto;

import com.bml.academia.enums.Perfil;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Formulário de cadastro/edição de um membro da equipe (administrador ou instrutor).
 * Assim como no {@link AlunoForm}, as validações de senha pertencem ao grupo {@link Cadastro}.
 */
public class EquipeForm {

    /** Grupo de validação aplicado apenas no cadastro (senha obrigatória). */
    public interface Cadastro {
    }

    private Long id;

    @NotBlank(message = "Informe o nome.")
    @Size(max = 120, message = "O nome deve ter no máximo 120 caracteres.")
    private String nome;

    @NotBlank(message = "Informe o usuário de acesso.")
    @Size(min = 3, max = 50, message = "O usuário deve ter entre 3 e 50 caracteres.")
    @Pattern(regexp = "^[a-zA-Z0-9._-]*$",
            message = "Use apenas letras, números, ponto, hífen ou sublinhado.")
    private String username;

    @NotNull(message = "Selecione o perfil.")
    private Perfil perfil;

    @NotBlank(groups = Cadastro.class, message = "Informe a senha.")
    @Size(min = 6, max = 72, groups = Cadastro.class,
            message = "A senha deve ter entre 6 e 72 caracteres.")
    private String senha;

    private String confirmacaoSenha;

    @AssertTrue(groups = Cadastro.class, message = "A confirmação não confere com a senha.")
    public boolean isSenhaConfirmada() {
        return senha == null || senha.equals(confirmacaoSenha);
    }

    public boolean isNovo() {
        return id == null;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public Perfil getPerfil() {
        return perfil;
    }

    public void setPerfil(Perfil perfil) {
        this.perfil = perfil;
    }

    public String getSenha() {
        return senha;
    }

    public void setSenha(String senha) {
        this.senha = senha;
    }

    public String getConfirmacaoSenha() {
        return confirmacaoSenha;
    }

    public void setConfirmacaoSenha(String confirmacaoSenha) {
        this.confirmacaoSenha = confirmacaoSenha;
    }
}
