package com.bml.academia.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.br.CPF;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * Formulário de cadastro/edição de aluno.
 * É uma classe mutável (JavaBean) porque o Thymeleaf (th:field) e o data binding do
 * Spring MVC trabalham com getters/setters para reexibir o formulário com erros.
 *
 * As validações de senha pertencem ao grupo {@link Cadastro}: só valem na criação.
 */
public class AlunoForm {

    /** Grupo de validação aplicado apenas no cadastro (senha obrigatória). */
    public interface Cadastro {
    }

    private Long id;

    @NotBlank(message = "Informe o nome completo.")
    @Size(max = 120, message = "O nome deve ter no máximo 120 caracteres.")
    private String nome;

    /** Opcional. Em branco vira null (o setter normaliza); se informado, precisa ser um CPF válido. */
    @CPF(message = "Informe um CPF válido.")
    private String cpf;

    @NotNull(message = "Informe a data de nascimento.")
    @Past(message = "A data de nascimento deve estar no passado.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dataNascimento;

    @NotBlank(message = "Informe o e-mail.")
    @Email(message = "E-mail inválido.")
    @Size(max = 120, message = "O e-mail deve ter no máximo 120 caracteres.")
    private String email;

    @NotBlank(message = "Informe o telefone.")
    // O padrão aceita vazio para que, nesse caso, apenas o @NotBlank seja exibido
    @Pattern(regexp = "^([0-9()+\\-\\s]{8,20})?$",
            message = "Telefone inválido. Use números, espaços, parênteses ou hífen.")
    private String telefone;

    @NotNull(message = "Informe a data de matrícula.")
    @PastOrPresent(message = "A data de matrícula não pode estar no futuro.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dataMatricula;

    @NotBlank(message = "Informe o usuário de acesso.")
    @Size(min = 3, max = 50, message = "O usuário deve ter entre 3 e 50 caracteres.")
    @Pattern(regexp = "^[a-zA-Z0-9._-]*$",
            message = "Use apenas letras, números, ponto, hífen ou sublinhado.")
    private String username;

    @NotBlank(groups = Cadastro.class, message = "Informe a senha.")
    @Size(min = 6, max = 72, groups = Cadastro.class,
            message = "A senha deve ter entre 6 e 72 caracteres.")
    private String senha;

    private String confirmacaoSenha;

    /** Validação entre campos: a confirmação precisa ser igual à senha. */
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

    public String getCpf() {
        return cpf;
    }

    public void setCpf(String cpf) {
        this.cpf = (cpf == null || cpf.isBlank()) ? null : cpf.trim();
    }

    public LocalDate getDataNascimento() {
        return dataNascimento;
    }

    public void setDataNascimento(LocalDate dataNascimento) {
        this.dataNascimento = dataNascimento;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    public LocalDate getDataMatricula() {
        return dataMatricula;
    }

    public void setDataMatricula(LocalDate dataMatricula) {
        this.dataMatricula = dataMatricula;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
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
