package com.bml.academia.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.DefaultRedirectStrategy;
import org.springframework.security.web.RedirectStrategy;
import org.springframework.security.web.WebAttributes;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Após um login bem-sucedido, redireciona o usuário para o painel do seu perfil.
 */
@Component
public class PerfilAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    private final RotaInicialResolver rotaInicialResolver;
    private final RedirectStrategy redirectStrategy = new DefaultRedirectStrategy();

    public PerfilAuthenticationSuccessHandler(RotaInicialResolver rotaInicialResolver) {
        this.rotaInicialResolver = rotaInicialResolver;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        limparErroDeAutenticacao(request);
        redirectStrategy.sendRedirect(request, response, rotaInicialResolver.resolver(authentication));
    }

    /** Remove da sessão um eventual erro de uma tentativa de login anterior. */
    private void limparErroDeAutenticacao(HttpServletRequest request) {
        var session = request.getSession(false);
        if (session != null) {
            session.removeAttribute(WebAttributes.AUTHENTICATION_EXCEPTION);
        }
    }
}
