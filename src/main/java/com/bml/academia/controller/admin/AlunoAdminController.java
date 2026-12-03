package com.bml.academia.controller.admin;

import com.bml.academia.controller.ErrosFormulario;
import com.bml.academia.dto.AlunoForm;
import com.bml.academia.dto.RedefinirSenhaForm;
import com.bml.academia.enums.Status;
import com.bml.academia.exception.RegraNegocioException;
import com.bml.academia.service.AlunoService;
import jakarta.validation.Valid;
import jakarta.validation.groups.Default;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

/**
 * Telas administrativas de alunos: listagem, cadastro, edição, ativação e senha.
 * Toda regra de negócio fica no {@link AlunoService}; aqui só há navegação.
 */
@Controller
@RequestMapping("/admin/alunos")
public class AlunoAdminController {

    private static final String VIEW_LISTA = "admin/alunos/lista";
    private static final String VIEW_FORM = "admin/alunos/form";
    private static final String VIEW_SENHA = "admin/alunos/senha";
    private static final String REDIRECT_LISTA = "redirect:/admin/alunos";

    private final AlunoService alunoService;

    public AlunoAdminController(AlunoService alunoService) {
        this.alunoService = alunoService;
    }

    // ------------------------------------------------------------------ listagem

    @GetMapping
    public String listar(@RequestParam(required = false) String termo,
                         @RequestParam(required = false) Status status,
                         @PageableDefault(size = 10, sort = "nome") Pageable pageable,
                         Model model) {
        model.addAttribute("pagina", alunoService.listar(termo, status, pageable));
        model.addAttribute("termo", termo);
        model.addAttribute("status", status);
        model.addAttribute("statusOpcoes", Status.values());
        return VIEW_LISTA;
    }

    // ------------------------------------------------------------------ cadastro

    @GetMapping("/novo")
    public String novo(Model model) {
        AlunoForm form = new AlunoForm();
        form.setDataMatricula(LocalDate.now());
        model.addAttribute("aluno", form);
        return VIEW_FORM;
    }

    @PostMapping
    public String cadastrar(@Validated({Default.class, AlunoForm.Cadastro.class})
                            @ModelAttribute("aluno") AlunoForm form,
                            BindingResult result,
                            RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return VIEW_FORM;
        }
        try {
            alunoService.cadastrar(form);
        } catch (RegraNegocioException e) {
            ErrosFormulario.registrar(result, e);
            return VIEW_FORM;
        }
        redirect.addFlashAttribute("sucesso", "Aluno cadastrado com sucesso.");
        return REDIRECT_LISTA;
    }

    // ------------------------------------------------------------------ edição

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("aluno", alunoService.buscarParaEdicao(id));
        return VIEW_FORM;
    }

    @PostMapping("/{id}")
    public String atualizar(@PathVariable Long id,
                            @Valid @ModelAttribute("aluno") AlunoForm form,
                            BindingResult result,
                            RedirectAttributes redirect) {
        form.setId(id);
        if (result.hasErrors()) {
            return VIEW_FORM;
        }
        try {
            alunoService.atualizar(id, form);
        } catch (RegraNegocioException e) {
            ErrosFormulario.registrar(result, e);
            return VIEW_FORM;
        }
        redirect.addFlashAttribute("sucesso", "Aluno atualizado com sucesso.");
        return REDIRECT_LISTA;
    }

    // ------------------------------------------------------------------ status

    @PostMapping("/{id}/ativar")
    public String ativar(@PathVariable Long id, RedirectAttributes redirect) {
        alunoService.ativar(id);
        redirect.addFlashAttribute("sucesso", "Aluno ativado. O acesso ao sistema foi liberado.");
        return REDIRECT_LISTA;
    }

    @PostMapping("/{id}/desativar")
    public String desativar(@PathVariable Long id, RedirectAttributes redirect) {
        alunoService.desativar(id);
        redirect.addFlashAttribute("sucesso", "Aluno desativado. O acesso ao sistema foi bloqueado.");
        return REDIRECT_LISTA;
    }

    // ------------------------------------------------------------------ senha

    @GetMapping("/{id}/senha")
    public String formSenha(@PathVariable Long id, Model model) {
        model.addAttribute("aluno", alunoService.buscarResumo(id));
        model.addAttribute("senhaForm", new RedefinirSenhaForm());
        return VIEW_SENHA;
    }

    @PostMapping("/{id}/senha")
    public String redefinirSenha(@PathVariable Long id,
                                 @Valid @ModelAttribute("senhaForm") RedefinirSenhaForm form,
                                 BindingResult result,
                                 Model model,
                                 RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("aluno", alunoService.buscarResumo(id));
            return VIEW_SENHA;
        }
        alunoService.redefinirSenha(id, form.getNovaSenha());
        redirect.addFlashAttribute("sucesso", "Senha redefinida com sucesso.");
        return REDIRECT_LISTA;
    }
}
