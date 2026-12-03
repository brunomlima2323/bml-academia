package com.bml.academia.controller.admin;

import com.bml.academia.controller.ErrosFormulario;
import com.bml.academia.dto.ExercicioForm;
import com.bml.academia.enums.GrupoMuscular;
import com.bml.academia.enums.TipoExercicio;
import com.bml.academia.exception.RegraNegocioException;
import com.bml.academia.service.ExercicioImagemResolver;
import com.bml.academia.service.ExercicioService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Telas administrativas do catálogo de exercícios.
 */
@Controller
@RequestMapping("/admin/exercicios")
public class ExercicioAdminController {

    private static final String VIEW_LISTA = "admin/exercicios/lista";
    private static final String VIEW_FORM = "admin/exercicios/form";
    private static final String REDIRECT_LISTA = "redirect:/admin/exercicios";

    private final ExercicioService exercicioService;
    private final ExercicioImagemResolver imagemResolver;

    public ExercicioAdminController(ExercicioService exercicioService,
                                    ExercicioImagemResolver imagemResolver) {
        this.exercicioService = exercicioService;
        this.imagemResolver = imagemResolver;
    }

    /** Opções dos selects, disponíveis em todas as telas deste controller. */
    @ModelAttribute("gruposMusculares")
    public GrupoMuscular[] gruposMusculares() {
        return GrupoMuscular.values();
    }

    @ModelAttribute("tiposExercicio")
    public TipoExercicio[] tiposExercicio() {
        return TipoExercicio.values();
    }

    // ------------------------------------------------------------------ listagem

    @GetMapping
    public String listar(@RequestParam(required = false) String termo,
                         @RequestParam(required = false) GrupoMuscular grupo,
                         @PageableDefault(size = 12, sort = "nome") Pageable pageable,
                         Model model) {
        model.addAttribute("pagina", exercicioService.listar(termo, grupo, pageable));
        model.addAttribute("termo", termo);
        model.addAttribute("grupo", grupo);
        return VIEW_LISTA;
    }

    // ------------------------------------------------------------------ cadastro

    @GetMapping("/novo")
    public String novo(Model model) {
        ExercicioForm form = new ExercicioForm();
        model.addAttribute("exercicio", form);
        return exibirFormulario(form, null, model);
    }

    @PostMapping
    public String cadastrar(@Valid @ModelAttribute("exercicio") ExercicioForm form,
                            BindingResult result,
                            Model model,
                            RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return exibirFormulario(form, result, model);
        }
        try {
            exercicioService.cadastrar(form);
        } catch (RegraNegocioException e) {
            ErrosFormulario.registrar(result, e);
            return exibirFormulario(form, result, model);
        }
        redirect.addFlashAttribute("sucesso", "Exercício cadastrado com sucesso.");
        return REDIRECT_LISTA;
    }

    // ------------------------------------------------------------------ edição

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        ExercicioForm form = exercicioService.buscarParaEdicao(id);
        model.addAttribute("exercicio", form);
        return exibirFormulario(form, null, model);
    }

    @PostMapping("/{id}")
    public String atualizar(@PathVariable Long id,
                            @Valid @ModelAttribute("exercicio") ExercicioForm form,
                            BindingResult result,
                            Model model,
                            RedirectAttributes redirect) {
        form.setId(id);
        if (result.hasErrors()) {
            return exibirFormulario(form, result, model);
        }
        try {
            exercicioService.atualizar(id, form);
        } catch (RegraNegocioException e) {
            ErrosFormulario.registrar(result, e);
            return exibirFormulario(form, result, model);
        }
        redirect.addFlashAttribute("sucesso", "Exercício atualizado com sucesso.");
        return REDIRECT_LISTA;
    }

    // ------------------------------------------------------------------ exclusão

    @PostMapping("/{id}/excluir")
    public String excluir(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            exercicioService.excluir(id);
            redirect.addFlashAttribute("sucesso", "Exercício excluído com sucesso.");
        } catch (RegraNegocioException e) {
            redirect.addFlashAttribute("erro", e.getMessage());
        }
        return REDIRECT_LISTA;
    }

    // ------------------------------------------------------------------ apoio

    /**
     * Prepara a pré-visualização da imagem: um endereço reprovado na validação
     * (ex.: "javascript:...") nunca chega ao HTML; nesse caso usa-se a imagem padrão.
     */
    private String exibirFormulario(ExercicioForm form, BindingResult result, Model model) {
        boolean imagemInvalida = result != null && result.hasFieldErrors("imagemUrl");
        model.addAttribute("imagemPreview", imagemInvalida
                ? imagemResolver.getImagemPadrao()
                : imagemResolver.resolver(form.getImagemUrl()));
        return VIEW_FORM;
    }
}
