package com.bml.academia.controller.admin;

import com.bml.academia.controller.DecimalFlexivelEditor;
import com.bml.academia.controller.ErrosFormulario;
import com.bml.academia.dto.SerieForm;
import com.bml.academia.dto.TreinoDTO;
import com.bml.academia.exception.RegraNegocioException;
import com.bml.academia.service.ExercicioService;
import com.bml.academia.service.SerieService;
import com.bml.academia.service.TreinoService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

/**
 * Exercícios dentro de um treino: adicionar, editar, remover e mover (↑/↓).
 * Todas as rotas ficam sob /admin/treinos/{treinoId}/series e voltam para o detalhe do treino.
 */
@Controller
@RequestMapping("/admin/treinos/{treinoId}/series")
public class SerieAdminController {

    private static final String VIEW_FORM = "admin/treinos/serie-form";

    private final SerieService serieService;
    private final TreinoService treinoService;
    private final ExercicioService exercicioService;

    public SerieAdminController(SerieService serieService,
                                TreinoService treinoService,
                                ExercicioService exercicioService) {
        this.serieService = serieService;
        this.treinoService = treinoService;
        this.exercicioService = exercicioService;
    }

    /** Peso sugerido aceita vírgula ou ponto como separador decimal. */
    @InitBinder("serie")
    public void configurarConversoes(WebDataBinder binder) {
        binder.registerCustomEditor(BigDecimal.class, new DecimalFlexivelEditor());
    }

    /** Treino do caminho; um id inexistente resulta em 404 em qualquer rota deste controller. */
    @ModelAttribute("treino")
    public TreinoDTO treino(@PathVariable Long treinoId) {
        return treinoService.buscar(treinoId);
    }

    // ------------------------------------------------------------------ adicionar

    @GetMapping("/nova")
    public String nova(Model model) {
        model.addAttribute("serie", new SerieForm());
        return exibirFormulario(model);
    }

    @PostMapping
    public String adicionar(@PathVariable Long treinoId,
                            @Valid @ModelAttribute("serie") SerieForm form,
                            BindingResult result,
                            Model model,
                            RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return exibirFormulario(model);
        }
        try {
            serieService.adicionar(treinoId, form);
        } catch (RegraNegocioException e) {
            ErrosFormulario.registrar(result, e);
            return exibirFormulario(model);
        }
        redirect.addFlashAttribute("sucesso", "Exercício adicionado ao treino.");
        return voltarParaTreino(treinoId);
    }

    // ------------------------------------------------------------------ editar

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long treinoId, @PathVariable Long id, Model model) {
        model.addAttribute("serie", serieService.buscarParaEdicao(treinoId, id));
        return exibirFormulario(model);
    }

    @PostMapping("/{id}")
    public String atualizar(@PathVariable Long treinoId,
                            @PathVariable Long id,
                            @Valid @ModelAttribute("serie") SerieForm form,
                            BindingResult result,
                            Model model,
                            RedirectAttributes redirect) {
        form.setId(id);
        if (result.hasErrors()) {
            return exibirFormulario(model);
        }
        try {
            serieService.atualizar(treinoId, id, form);
        } catch (RegraNegocioException e) {
            ErrosFormulario.registrar(result, e);
            return exibirFormulario(model);
        }
        redirect.addFlashAttribute("sucesso", "Exercício do treino atualizado.");
        return voltarParaTreino(treinoId);
    }

    // ------------------------------------------------------------------ remover e reordenar

    @PostMapping("/{id}/remover")
    public String remover(@PathVariable Long treinoId, @PathVariable Long id, RedirectAttributes redirect) {
        serieService.remover(treinoId, id);
        redirect.addFlashAttribute("sucesso", "Exercício removido do treino.");
        return voltarParaTreino(treinoId);
    }

    @PostMapping("/{id}/subir")
    public String subir(@PathVariable Long treinoId, @PathVariable Long id) {
        serieService.mover(treinoId, id, -1);
        return voltarParaTreino(treinoId);
    }

    @PostMapping("/{id}/descer")
    public String descer(@PathVariable Long treinoId, @PathVariable Long id) {
        serieService.mover(treinoId, id, 1);
        return voltarParaTreino(treinoId);
    }

    // ------------------------------------------------------------------ apoio

    private String exibirFormulario(Model model) {
        model.addAttribute("exercicios", exercicioService.listarOpcoes());
        return VIEW_FORM;
    }

    private static String voltarParaTreino(Long treinoId) {
        return "redirect:/admin/treinos/" + treinoId;
    }
}
