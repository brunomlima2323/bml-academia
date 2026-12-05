package com.bml.academia.security;

import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

/**
 * Encerra as sessões abertas de um usuário.
 *
 * O login só confere "ativo" e o perfil no momento da autenticação; sem isto, quem foi
 * desativado (ou mudou de perfil, ou teve a senha redefinida) continuaria usando a sessão
 * já aberta. A sessão marcada como expirada é derrubada no próximo acesso e o usuário
 * vai para /login?sessaoEncerrada.
 */
@Component
public class SessoesUsuario {

    private final SessionRegistry sessionRegistry;

    public SessoesUsuario(SessionRegistry sessionRegistry) {
        this.sessionRegistry = sessionRegistry;
    }

    /** @param username login com que a pessoa entrou (o valor de antes, se ele acabou de mudar) */
    public void encerrar(String username) {
        for (Object principal : sessionRegistry.getAllPrincipals()) {
            if (principal instanceof UserDetails usuario && usuario.getUsername().equals(username)) {
                sessionRegistry.getAllSessions(principal, false).forEach(SessionInformation::expireNow);
            }
        }
    }
}
