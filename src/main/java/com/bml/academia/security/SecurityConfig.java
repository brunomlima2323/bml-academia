package com.bml.academia.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.session.HttpSessionEventPublisher;

/**
 * Regras de autenticação e autorização da aplicação.
 * CSRF permanece habilitado (padrão): o Thymeleaf injeta o token em todo form com th:action.
 *
 * Perfis: /admin/** é a área da equipe (ADMIN e INSTRUTOR), exceto /admin/equipe/** (só ADMIN);
 * /aluno/** é só do ALUNO.
 *
 * As sessões ficam registradas no {@link SessionRegistry} (sem limite por usuário) para que
 * {@link SessoesUsuario} encerre na hora as sessões de quem foi desativado, mudou de perfil
 * ou teve a senha redefinida.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String[] ROTAS_PUBLICAS = {
            "/login", "/error", "/css/**", "/js/**", "/images/**", "/webjars/**"
    };

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Sessões abertas por usuário (consultado por {@link SessoesUsuario}). */
    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    /** Avisa o SessionRegistry quando uma sessão HTTP termina (logout ou expiração). */
    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   PerfilAuthenticationSuccessHandler successHandler,
                                                   SessionRegistry sessionRegistry) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(ROTAS_PUBLICAS).permitAll()
                        .requestMatchers("/admin/equipe/**").hasRole("ADMIN")
                        .requestMatchers("/admin/**").hasAnyRole("ADMIN", "INSTRUTOR")
                        .requestMatchers("/aluno/**").hasRole("ALUNO")
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .successHandler(successHandler)
                        .failureUrl("/login?erro")
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .permitAll())
                .sessionManagement(session -> session
                        .maximumSessions(-1)
                        .sessionRegistry(sessionRegistry)
                        .expiredUrl("/login?sessaoEncerrada"));

        return http.build();
    }
}
