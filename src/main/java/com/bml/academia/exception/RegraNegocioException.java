package com.bml.academia.exception;

/**
 * Violação de uma regra de negócio (ex.: CPF já cadastrado).
 * A mensagem é amigável e pode ser exibida diretamente ao usuário.
 * Quando a regra se refere a um campo do formulário, {@link #getCampo()} indica qual.
 */
public class RegraNegocioException extends RuntimeException {

    private final String campo;

    public RegraNegocioException(String mensagem) {
        this(null, mensagem);
    }

    public RegraNegocioException(String campo, String mensagem) {
        super(mensagem);
        this.campo = campo;
    }

    /** Nome do campo do formulário relacionado ao erro, ou {@code null} se for um erro geral. */
    public String getCampo() {
        return campo;
    }
}
