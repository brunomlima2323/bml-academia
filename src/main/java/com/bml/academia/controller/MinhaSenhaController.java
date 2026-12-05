package com.bml.academia.controller;

import com.bml.academia.dto.AlterarSenhaForm;
import com.bml.academia.exception.RegraNegocioException;
import com.bml.academia.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

/**
 * "Alterar minha senha" para os dois perfis. A regra é a mesma; muda só o layout da tela
 * e a rota, que fica dentro da área de cada perfil (/admin/** só ADMIN, /aluno/** só ALUNO).
 * O usuário é sempre o logado: não existe id na rota.
 */
@Controller
public class MinhaSenhaController {

    private static final String SUCESSO = "Senha alterada com sucesso. Use a nova senha no próximo acesso.";

    private final UsuarioService usuarioService;

    public MinhaSenhaController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    // ------------------------------------------------------------------ admin

    @GetMapping("/admin/minha-senha")
    public String formAdmin(Model model) {
        model.addAttribute("senhaForm", new AlterarSenhaForm());
        return "admin/minha-senha";
    }

    @PostMapping("/admin/minha-senha")
    public String alterarAdmin(@Valid @ModelAttribute("senhaForm") AlterarSenhaForm form, BindingResult result,
                               Principal principal, RedirectAttributes redirect) {
        return alterar(form, result, principal, redirect, "admin/minha-senha", "redirect:/admin");
    }

    // ------------------------------------------------------------------ aluno

    @GetMapping("/aluno/minha-senha")
    public String formAluno(Model model) {
        model.addAttribute("senhaForm", new AlterarSenhaForm());
        return "aluno/minha-senha";
    }

    @PostMapping("/aluno/minha-senha")
    public String alterarAluno(@Valid @ModelAttribute("senhaForm") AlterarSenhaForm form, BindingResult result,
                               Principal principal, RedirectAttributes redirect) {
        return alterar(form, result, principal, redirect, "aluno/minha-senha", "redirect:/aluno");
    }

    // ------------------------------------------------------------------ apoio

    private String alterar(AlterarSenhaForm form, BindingResult result, Principal principal,
                           RedirectAttributes redirect, String view, String destino) {
        if (result.hasErrors()) {
            return view;
        }
        try {
            usuarioService.alterarPropriaSenha(principal.getName(), form.getSenhaAtual(), form.getNovaSenha());
        } catch (RegraNegocioException e) {
            ErrosFormulario.registrar(result, e);
            return view;
        }
        redirect.addFlashAttribute("sucesso", SUCESSO);
        return destino;
    }
}
