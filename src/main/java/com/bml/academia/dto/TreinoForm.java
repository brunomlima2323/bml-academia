package com.bml.academia.dto;

import com.bml.academia.enums.Status;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Formulário de cadastro/edição de treino.
 */
public class TreinoForm {

    private Long id;

    @NotBlank(message = "Informe o nome do treino.")
    @Size(max = 100, message = "O nome deve ter no máximo 100 caracteres.")
    private String nome;

    @Size(max = 500, message = "A descrição deve ter no máximo 500 caracteres.")
    private String descricao;

    @NotBlank(message = "Informe a identificação do treino (ex.: A).")
    @Pattern(regexp = "^\\s*[A-Za-z0-9]{1,3}\\s*$", message = "Use de 1 a 3 letras ou números (ex.: A, B, C).")
    private String identificador;

    @NotNull(message = "Selecione o status.")
    private Status status = Status.ATIVO;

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

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public String getIdentificador() {
        return identificador;
    }

    public void setIdentificador(String identificador) {
        this.identificador = identificador;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }
}
