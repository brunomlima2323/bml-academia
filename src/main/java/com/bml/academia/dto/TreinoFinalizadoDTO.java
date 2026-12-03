package com.bml.academia.dto;

/**
 * Resultado da finalização de um treino, para a mensagem exibida ao aluno.
 *
 * @param proximoIdentificador treino que passa a ser o de hoje (nulo se não houver)
 */
public record TreinoFinalizadoDTO(String identificador, String nome, long feitos, int total,
                                  String proximoIdentificador, String proximoNome) {

    /** Ex.: "Treino A finalizado (4 de 5 exercícios). Próximo: B · Costas e Bíceps." */
    public String mensagem() {
        String texto = "Treino " + identificador + " finalizado (" + feitos + " de " + total + " exercícios).";
        if (proximoIdentificador != null) {
            texto += " Próximo: " + proximoIdentificador + " · " + proximoNome + ".";
        }
        return texto;
    }
}
