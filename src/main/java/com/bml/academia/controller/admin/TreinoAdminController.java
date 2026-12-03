package com.bml.academia.controller.admin;

import com.bml.academia.controller.ErrosFormulario;
import com.bml.academia.dto.TreinoDTO;
import com.bml.academia.dto.TreinoForm;
import com.bml.academia.enums.Status;
import com.bml.academia.exception.RegraNegocioException;
import com.bml.academia.service.ProgramacaoTreinoService;
import com.bml.academia.service.SerieService;
import com.bml.academia.service.TreinoService;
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

import java.util.List;

/**
 * Telas administrativas de treinos.
 * A listagem, o cadastro e a exclusão tratam dos MODELOS; o detalhe e a edição servem
 * também para o treino personalizado de um aluno (a tela indica de qual aluno ele é).
 */
@Controller
@RequestMapping("/admin/treinos")
public class TreinoAdminController {

    private static final String VIEW_LISTA = "admin/treinos/lista";
    private static final String VIEW_FORM = "admin/treinos/form";
    private static final String VIEW_DETALHE = "admin/treinos/detalhe";
    private static final String REDIRECT_LISTA = "redirect:/admin/treinos";

    private final TreinoService treinoService;
    private final SerieService serieService;
    private final ProgramacaoTreinoService programacaoService;

    public TreinoAdminController(TreinoService treinoService,
                                 SerieService serieService,
                                 ProgramacaoTreinoService programacaoService) {
        this.treinoService = treinoService;
        this.serieService = serieService;
        this.programacaoService = programacaoService;
    }

    @ModelAttribute("statusOpcoes")
    public Status[] statusOpcoes() {
        return Status.values();
    }

    // ------------------------------------------------------------------ listagem e detalhe

    @GetMapping
    public String listar(@RequestParam(required = false) String termo,
                         @RequestParam(required = false) Status status,
                         @PageableDefault(size = 10, sort = {"identificador", "nome"}) Pageable pageable,
                         Model model) {
        model.addAttribute("pagina", treinoService.listarModelos(termo, status, pageable));
        model.addAttribute("termo", termo);
        model.addAttribute("status", status);
        return VIEW_LISTA;
    }

    @GetMapping("/{id}")
    public String detalhe(@PathVariable Long id, Model model) {
        TreinoDTO treino = treinoService.buscar(id);
        model.addAttribute("treino", treino);
        model.addAttribute("series", serieService.listarPorTreino(id));
        model.addAttribute("alunos", treino.modelo() ? programacaoService.listarAlunosDoModelo(id) : List.of());
        return VIEW_DETALHE;
    }

    // ------------------------------------------------------------------ cadastro (modelo)

    @GetMapping("/novo")
    public String novo(Model model) {
        model.addAttribute("treinoForm", new TreinoForm());
        return VIEW_FORM;
    }

    @PostMapping
    public String cadastrar(@Valid @ModelAttribute("treinoForm") TreinoForm form,
                            BindingResult result,
                            RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return VIEW_FORM;
        }
        Long id;
        try {
            id = treinoService.cadastrar(form);
        } catch (RegraNegocioException e) {
            ErrosFormulario.registrar(result, e);
            return VIEW_FORM;
        }
        redirect.addFlashAttribute("sucesso", "Treino cadastrado. Agora adicione os exercícios.");
        return REDIRECT_LISTA + "/" + id;
    }

    // ------------------------------------------------------------------ edição (modelo ou treino do aluno)

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("treinoForm", treinoService.buscarParaEdicao(id));
        return exibirFormularioEdicao(id, model);
    }

    @PostMapping("/{id}")
    public String atualizar(@PathVariable Long id,
                            @Valid @ModelAttribute("treinoForm") TreinoForm form,
                            BindingResult result,
                            Model model,
                            RedirectAttributes redirect) {
        form.setId(id);
        if (result.hasErrors()) {
            return exibirFormularioEdicao(id, model);
        }
        try {
            treinoService.atualizar(id, form);
        } catch (RegraNegocioException e) {
            ErrosFormulario.registrar(result, e);
            return exibirFormularioEdicao(id, model);
        }
        redirect.addFlashAttribute("sucesso", "Treino atualizado com sucesso.");
        return REDIRECT_LISTA + "/" + id;
    }

    // ------------------------------------------------------------------ exclusão (modelo)

    @PostMapping("/{id}/excluir")
    public String excluir(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            treinoService.excluir(id);
        } catch (RegraNegocioException e) {
            redirect.addFlashAttribute("erro", e.getMessage());
            return REDIRECT_LISTA + "/" + id;
        }
        redirect.addFlashAttribute("sucesso", "Treino excluído com sucesso.");
        return REDIRECT_LISTA;
    }

    // ------------------------------------------------------------------ apoio

    /** O formulário de edição mostra de quem é o treino (modelo ou aluno) no breadcrumb. */
    private String exibirFormularioEdicao(Long id, Model model) {
        model.addAttribute("treino", treinoService.buscar(id));
        return VIEW_FORM;
    }
}
