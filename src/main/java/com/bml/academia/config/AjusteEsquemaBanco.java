package com.bml.academia.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Ajustes de esquema que o {@code ddl-auto=update} do Hibernate não faz sozinho
 * (ele cria tabelas e colunas novas, mas não altera o tipo de colunas existentes).
 *
 * Hoje há um único ajuste: em bancos criados antes do perfil INSTRUTOR, a coluna
 * USUARIO.PERFIL foi criada como ENUM nativo do H2 ('ADMIN','ALUNO') e recusaria o novo valor.
 * Ela é convertida para VARCHAR(20), sem perder dados.
 *
 * É idempotente: se a coluna já for VARCHAR, não faz nada. Roda antes dos demais inicializadores.
 */
@Component
@Order(0)
public class AjusteEsquemaBanco implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AjusteEsquemaBanco.class);

    private static final String TIPO_DA_COLUNA_PERFIL = """
            SELECT DATA_TYPE FROM INFORMATION_SCHEMA.COLUMNS
             WHERE TABLE_SCHEMA = 'PUBLIC' AND TABLE_NAME = 'USUARIO' AND COLUMN_NAME = 'PERFIL'
            """;

    private final JdbcTemplate jdbcTemplate;

    public AjusteEsquemaBanco(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) {
        converterColunaPerfilParaVarchar();
    }

    void converterColunaPerfilParaVarchar() {
        String tipo = jdbcTemplate.query(TIPO_DA_COLUNA_PERFIL, rs -> rs.next() ? rs.getString(1) : null);
        if (!"ENUM".equalsIgnoreCase(tipo)) {
            return;
        }
        jdbcTemplate.execute("ALTER TABLE USUARIO ALTER COLUMN PERFIL SET DATA TYPE VARCHAR(20)");
        log.info("Coluna USUARIO.PERFIL convertida de ENUM para VARCHAR(20) (necessário para o perfil INSTRUTOR).");
    }
}
