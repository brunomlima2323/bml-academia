package com.bml.academia.controller;

import org.springframework.util.StringUtils;

import java.beans.PropertyEditorSupport;
import java.math.BigDecimal;

/**
 * Converte o texto de campos decimais aceitando vírgula ou ponto ("22,5" ou "22.5").
 * Exibe o valor com vírgula e sem zeros à direita ("20.00" → "20", "22.50" → "22,5").
 * Valor inválido gera erro de conversão (typeMismatch), exibido junto ao campo.
 */
public class DecimalFlexivelEditor extends PropertyEditorSupport {

    @Override
    public void setAsText(String texto) {
        if (!StringUtils.hasText(texto)) {
            setValue(null);
            return;
        }
        try {
            setValue(new BigDecimal(texto.trim().replace(',', '.')));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Número inválido: " + texto, e);
        }
    }

    @Override
    public String getAsText() {
        Object valor = getValue();
        if (valor == null) {
            return "";
        }
        return ((BigDecimal) valor).stripTrailingZeros().toPlainString().replace('.', ',');
    }
}
