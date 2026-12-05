package com.bml.academia.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Teste unitário (sem Spring) da regra de redirecionamento por perfil.
 */
class RotaInicialResolverTest {

    private final RotaInicialResolver resolver = new RotaInicialResolver();

    @Test
    void adminVaiParaPainelAdmin() {
        var auth = new TestingAuthenticationToken("admin", null, "ROLE_ADMIN");
        assertThat(resolver.resolver(auth)).isEqualTo("/admin");
    }

    @Test
    void instrutorVaiParaPainelDaEquipe() {
        var auth = new TestingAuthenticationToken("instrutor", null, "ROLE_INSTRUTOR");
        assertThat(resolver.resolver(auth)).isEqualTo("/admin");
    }

    @Test
    void alunoVaiParaPainelAluno() {
        var auth = new TestingAuthenticationToken("aluno", null, "ROLE_ALUNO");
        assertThat(resolver.resolver(auth)).isEqualTo("/aluno");
    }

    @Test
    void semPerfilConhecidoVaiParaLogin() {
        var auth = new TestingAuthenticationToken("x", null, "ROLE_OUTRO");
        assertThat(resolver.resolver(auth)).isEqualTo("/login");
    }

    @Test
    void semAutenticacaoVaiParaLogin() {
        assertThat(resolver.resolver(null)).isEqualTo("/login");
    }
}
