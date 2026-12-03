package com.bml.academia.dto;

import com.bml.academia.enums.GrupoMuscular;
import com.bml.academia.enums.TipoExercicio;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Formulário de cadastro/edição de exercício.
 */
public class ExercicioForm {

    /**
     * Aceita vazio, um caminho local em /images/ (sem "..") ou uma URL http(s).
     * Bloqueia esquemas perigosos como "javascript:" e "data:".
     */
    public static final String PADRAO_IMAGEM =
            "^$|^/images/(?!.*\\.\\.)[\\w\\-./]+$|^https?://[^\\s\"'<>]+$";

    private Long id;

    @NotBlank(message = "Informe o nome do exercício.")
    @Size(max = 100, message = "O nome deve ter no máximo 100 caracteres.")
    private String nome;

    @Size(max = 1000, message = "A descrição deve ter no máximo 1000 caracteres.")
    private String descricao;

    @NotNull(message = "Selecione o grupo muscular.")
    private GrupoMuscular grupoMuscular;

    @NotNull(message = "Selecione o tipo de exercício.")
    private TipoExercicio tipo;

    @Size(max = 500, message = "O endereço da imagem deve ter no máximo 500 caracteres.")
    @Pattern(regexp = PADRAO_IMAGEM,
            message = "Informe um caminho iniciado por /images/ ou uma URL http(s).")
    private String imagemUrl;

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

    public GrupoMuscular getGrupoMuscular() {
        return grupoMuscular;
    }

    public void setGrupoMuscular(GrupoMuscular grupoMuscular) {
        this.grupoMuscular = grupoMuscular;
    }

    public TipoExercicio getTipo() {
        return tipo;
    }

    public void setTipo(TipoExercicio tipo) {
        this.tipo = tipo;
    }

    public String getImagemUrl() {
        return imagemUrl;
    }

    public void setImagemUrl(String imagemUrl) {
        this.imagemUrl = imagemUrl;
    }
}
