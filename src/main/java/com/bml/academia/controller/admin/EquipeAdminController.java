package com.bml.academia.controller.admin;

import com.bml.academia.controller.ErrosFormulario;
import com.bml.academia.dto.EquipeForm;
import com.bml.academia.dto.RedefinirSenhaForm;
import com.bml.academia.enums.Perfil;
import com.bml.academia.exception.RegraNegocioException;
import com.bml.academia.service.EquipeService;
import jakarta.validation.Valid;
import jakarta.validation.groups.Default;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.List;

/**
 * Tela "Equipe": o administrador cadastra outros administradores e instrutores,
 * edita, ativa/desativa e redefine senhas. Somente ADMIN (regra em SecurityConfig).
 */
@Controller
@RequestMapping("/admin/equipe")
public class EquipeAdminController {

    private static final String VIEW_LISTA = "admin/equipe/lista";
    private static final String VIEW_FORM = "admin/equipe/form";
    private static final String VIEW_SENHA = "admin/equipe/senha";
    private static final String REDIRECT_LISTA = "redirect:/admin/equipe";

    private final EquipeService equipeService;

    public EquipeAdminController(EquipeService equipeService) {
        this.equipeService = equipeService;
    }

    /** Opções do campo "Perfil" nos formulários. */
    @ModelAttribute("perfisEquipe")
    public List<Perfil> perfisEquipe() {
        return List.of(Perfil.ADMIN, Perfil.INSTRUTOR);
    }

    // ------------------------------------------------------------------ listagem

    @GetMapping
    public String listar(Principal principal, Model model) {
        model.addAttribute("membros", equipeService.listar(principal.getName()));
        return VIEW_LISTA;
    }

    // ------------------------------------------------------------------ cadastro

    @GetMapping("/novo")
    public String novo(Model model) {
        EquipeForm form = new EquipeForm();
        form.setPerfil(Perfil.INSTRUTOR);
        model.addAttribute("membro", form);
        return VIEW_FORM;
    }

    @PostMapping
    public String cadastrar(@Validated({Default.class, EquipeForm.Cadastro.class})
                            @ModelAttribute("membro") EquipeForm form,
                            BindingResult result,
                            RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return VIEW_FORM;
        }
        try {
            equipeService.cadastrar(form);
        } catch (RegraNegocioException e) {
            ErrosFormulario.registrar(result, e);
            return VIEW_FORM;
        }
        redirect.addFlashAttribute("sucesso",
                form.getPerfil().getDescricao() + " cadastrado com sucesso.");
        return REDIRECT_LISTA;
    }

    // ------------------------------------------------------------------ edição

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("membro", equipeService.buscarParaEdicao(id));
        return VIEW_FORM;
    }

    @PostMapping("/{id}")
    public String atualizar(@PathVariable Long id,
                            @Valid @ModelAttribute("membro") EquipeForm form,
                            BindingResult result,
                            Principal principal,
                            RedirectAttributes redirect) {
        form.setId(id);
        if (result.hasErrors()) {
            return VIEW_FORM;
        }
        try {
            equipeService.atualizar(id, form, principal.getName());
        } catch (RegraNegocioException e) {
            ErrosFormulario.registrar(result, e);
            return VIEW_FORM;
        }
        redirect.addFlashAttribute("sucesso", "Cadastro atualizado com sucesso.");
        return REDIRECT_LISTA;
    }

    // ------------------------------------------------------------------ status

    @PostMapping("/{id}/ativar")
    public String ativar(@PathVariable Long id, RedirectAttributes redirect) {
        equipeService.ativar(id);
        redirect.addFlashAttribute("sucesso", "Acesso liberado.");
        return REDIRECT_LISTA;
    }

    @PostMapping("/{id}/desativar")
    public String desativar(@PathVariable Long id, Principal principal, RedirectAttributes redirect) {
        try {
            equipeService.desativar(id, principal.getName());
            redirect.addFlashAttribute("sucesso", "Acesso bloqueado. As sessões abertas foram encerradas.");
        } catch (RegraNegocioException e) {
            redirect.addFlashAttribute("erro", e.getMessage());
        }
        return REDIRECT_LISTA;
    }

    // ------------------------------------------------------------------ senha

    @GetMapping("/{id}/senha")
    public String formSenha(@PathVariable Long id, Principal principal, Model model) {
        model.addAttribute("membro", equipeService.buscar(id, principal.getName()));
        model.addAttribute("senhaForm", new RedefinirSenhaForm());
        return VIEW_SENHA;
    }

    @PostMapping("/{id}/senha")
    public String redefinirSenha(@PathVariable Long id,
                                 @Valid @ModelAttribute("senhaForm") RedefinirSenhaForm form,
                                 BindingResult result,
                                 Principal principal,
                                 Model model,
                                 RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("membro", equipeService.buscar(id, principal.getName()));
            return VIEW_SENHA;
        }
        try {
            equipeService.redefinirSenha(id, form.getNovaSenha(), principal.getName());
        } catch (RegraNegocioException e) {
            redirect.addFlashAttribute("erro", e.getMessage());
            return REDIRECT_LISTA;
        }
        redirect.addFlashAttribute("sucesso", "Senha redefinida com sucesso.");
        return REDIRECT_LISTA;
    }
}
