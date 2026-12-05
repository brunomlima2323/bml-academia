package com.bml.academia.controller.aluno;

import com.bml.academia.dto.CargaAjustadaDTO;
import com.bml.academia.dto.TreinoDoAlunoDTO;
import com.bml.academia.exception.RegraNegocioException;
import com.bml.academia.service.AreaAlunoService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.security.Principal;

/**
 * Área do aluno: painel, treino atual (com marcação de exercícios) e consulta dos demais treinos.
 * O aluno é sempre o usuário autenticado (Principal), nunca um id vindo da requisição.
 */
@Controller
@RequestMapping("/aluno")
public class AlunoPainelController {

    private final AreaAlunoService areaAlunoService;

    public AlunoPainelController(AreaAlunoService areaAlunoService) {
        this.areaAlunoService = areaAlunoService;
    }

    @GetMapping
    public String painel(Principal principal, Model model) {
        model.addAttribute("painel", areaAlunoService.montarPainel(principal.getName()));
        return "aluno/painel";
    }

    /** Treino atual do rodízio. Sem treino programado, a tela mostra um aviso. */
    @GetMapping("/treino")
    public String treinoAtual(Principal principal, Model model) {
        model.addAttribute("treino", areaAlunoService.treinoAtual(principal.getName()).orElse(null));
        return "aluno/treino";
    }

    /** Consulta de um treino da sequência. Se for o atual, vai para a tela de execução. */
    @GetMapping("/treinos/{treinoId}")
    public String verTreino(@PathVariable Long treinoId, Principal principal, Model model) {
        TreinoDoAlunoDTO treino = areaAlunoService.verTreino(principal.getName(), treinoId);
        if (treino.atual()) {
            return "redirect:/aluno/treino";
        }
        model.addAttribute("treino", treino);
        return "aluno/treino";
    }

    /** Marca/desmarca um exercício e volta para o mesmo ponto da lista. */
    @PostMapping("/treino/series/{serieId}/alternar")
    public String alternarExercicio(@PathVariable Long serieId, Principal principal,
                                    RedirectAttributes redirect) {
        try {
            areaAlunoService.alternarExercicio(principal.getName(), serieId);
        } catch (RegraNegocioException ex) {
            redirect.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/aluno/treino#serie-" + serieId;
    }

    /**
     * O aluno ajusta a própria carga de um exercício (campo vazio = sem carga)
     * e volta para o mesmo exercício, na tela de hoje ou na consulta do treino.
     */
    @PostMapping("/treino/series/{serieId}/carga")
    public String ajustarCarga(@PathVariable Long serieId,
                               @RequestParam(required = false) BigDecimal carga,
                               Principal principal, RedirectAttributes redirect) {
        try {
            CargaAjustadaDTO ajuste = areaAlunoService.ajustarCarga(principal.getName(), serieId, carga);
            redirect.addFlashAttribute("sucesso", "Carga atualizada.");
            String tela = ajuste.treinoAtual() ? "/aluno/treino" : "/aluno/treinos/" + ajuste.treinoId();
            return "redirect:" + tela + "#serie-" + serieId;
        } catch (RegraNegocioException ex) {
            redirect.addFlashAttribute("erro", ex.getMessage());
            return "redirect:/aluno/treino#serie-" + serieId;
        }
    }

    /** Finaliza o treino de hoje; o rodízio avança e o aluno volta ao painel com o próximo treino. */
    @PostMapping("/treino/finalizar")
    public String finalizarTreino(Principal principal, RedirectAttributes redirect) {
        try {
            redirect.addFlashAttribute("sucesso", areaAlunoService.finalizarTreino(principal.getName()).mensagem());
            return "redirect:/aluno";
        } catch (RegraNegocioException ex) {
            redirect.addFlashAttribute("erro", ex.getMessage());
            return "redirect:/aluno/treino";
        }
    }
}
