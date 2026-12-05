package com.bml.academia.security;

import com.bml.academia.enums.Perfil;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;

/**
 * Ponto único que decide para onde cada perfil vai após o login
 * (usado pelo success handler e pela rota "/").
 */
@Component
public class RotaInicialResolver {

    public static final String ROTA_ADMIN = "/admin";
    public static final String ROTA_ALUNO = "/aluno";
    public static final String ROTA_LOGIN = "/login";

    public String resolver(Authentication authentication) {
        if (authentication == null) {
            return ROTA_LOGIN;
        }
        // Administrador e instrutor usam a mesma área da equipe
        if (possuiPerfil(authentication, Perfil.ADMIN) || possuiPerfil(authentication, Perfil.INSTRUTOR)) {
            return ROTA_ADMIN;
        }
        if (possuiPerfil(authentication, Perfil.ALUNO)) {
            return ROTA_ALUNO;
        }
        return ROTA_LOGIN;
    }

    private boolean possuiPerfil(Authentication authentication, Perfil perfil) {
        String role = "ROLE_" + perfil.name();
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(role::equals);
    }
}
