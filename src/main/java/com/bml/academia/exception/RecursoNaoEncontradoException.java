package com.bml.academia.exception;

/**
 * Registro solicitado não existe (ex.: aluno com id inexistente).
 * Tratada pelo {@link GlobalExceptionHandler}, que exibe a página 404.
 */
public class RecursoNaoEncontradoException extends RuntimeException {

    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
