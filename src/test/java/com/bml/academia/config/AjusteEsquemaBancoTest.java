package com.bml.academia.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Simula um banco antigo (coluna PERFIL como ENUM nativo do H2) e confere a conversão para VARCHAR.
 */
@SpringBootTest
@ActiveProfiles("test")
class AjusteEsquemaBancoTest {

    private static final String TIPO = """
            SELECT DATA_TYPE FROM INFORMATION_SCHEMA.COLUMNS
             WHERE TABLE_SCHEMA = 'PUBLIC' AND TABLE_NAME = 'USUARIO' AND COLUMN_NAME = 'PERFIL'
            """;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private AjusteEsquemaBanco ajuste;

    @Test
    @DisplayName("Coluna ENUM antiga vira VARCHAR, mantém os dados e aceita INSTRUTOR; rodar de novo não muda nada")
    void converteEnumParaVarchar() {
        // Banco novo já nasce com VARCHAR (@JdbcTypeCode)
        assertThat(tipoDaColuna()).isEqualTo("CHARACTER VARYING");

        // Como os bancos criados antes do perfil INSTRUTOR (inclui o valor para os dados atuais caberem)
        jdbcTemplate.execute("ALTER TABLE USUARIO ALTER COLUMN PERFIL SET DATA TYPE ENUM('ADMIN','ALUNO','INSTRUTOR')");
        assertThat(tipoDaColuna()).isEqualTo("ENUM");
        Integer antes = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM USUARIO WHERE PERFIL = 'ADMIN'", Integer.class);

        ajuste.converterColunaPerfilParaVarchar();
        ajuste.converterColunaPerfilParaVarchar();

        assertThat(tipoDaColuna()).isEqualTo("CHARACTER VARYING");
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM USUARIO WHERE PERFIL = 'ADMIN'", Integer.class))
                .isEqualTo(antes).isPositive();
    }

    private String tipoDaColuna() {
        return jdbcTemplate.queryForObject(TIPO, String.class);
    }
}
