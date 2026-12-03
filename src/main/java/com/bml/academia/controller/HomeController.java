package com.bml.academia.controller;

import com.bml.academia.security.RotaInicialResolver;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Rota raiz: envia o usuário autenticado para o painel do seu perfil.
 */
@Controller
public class HomeController {

    private final RotaInicialResolver rotaInicialResolver;

    public HomeController(RotaInicialResolver rotaInicialResolver) {
        this.rotaInicialResolver = rotaInicialResolver;
    }

    @GetMapping("/")
    public String home(Authentication authentication) {
        return "redirect:" + rotaInicialResolver.resolver(authentication);
    }
}
