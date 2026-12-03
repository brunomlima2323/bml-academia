package com.bml.academia.controller.admin;

import com.bml.academia.exception.RegraNegocioException;
import com.bml.academia.service.AlunoService;
import com.bml.academia.service.ProgramacaoTreinoService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Treinos de um aluno: consultar, receber um modelo (cópia personalizável), remover e definir a ordem.
 */
@Controller
@RequestMapping("/admin/alunos/{alunoId}/treinos")
public class ProgramacaoAdminController {

    private final AlunoService alunoService;
    private final ProgramacaoTreinoService programacaoService;

    public ProgramacaoAdminController(AlunoService alunoService, ProgramacaoTreinoService programacaoService) {
        this.alunoService = alunoService;
        this.programacaoService = programacaoService;
    }

    @GetMapping
    public String exibir(@PathVariable Long alunoId, Model model) {
        model.addAttribute("aluno", alunoService.buscarResumo(alunoId));
        model.addAttribute("programacao", programacaoService.listarPorAluno(alunoId));
        model.addAttribute("treinosDisponiveis", programacaoService.listarModelosDisponiveis(alunoId));
        return "admin/alunos/treinos";
    }

    @PostMapping
    public String associar(@PathVariable Long alunoId,
                           @RequestParam(required = false) Long treinoId,
                           RedirectAttributes redirect) {
        try {
            programacaoService.associar(alunoId, treinoId);
            redirect.addFlashAttribute("sucesso", "Treino copiado para o aluno. Clique no nome do treino para personalizá-lo.");
        } catch (RegraNegocioException e) {
            redirect.addFlashAttribute("erro", e.getMessage());
        }
        return voltar(alunoId);
    }

    @PostMapping("/{programacaoId}/remover")
    public String remover(@PathVariable Long alunoId, @PathVariable Long programacaoId,
                          RedirectAttributes redirect) {
        programacaoService.remover(alunoId, programacaoId);
        redirect.addFlashAttribute("sucesso", "Treino removido do aluno.");
        return voltar(alunoId);
    }

    @PostMapping("/{programacaoId}/subir")
    public String subir(@PathVariable Long alunoId, @PathVariable Long programacaoId) {
        programacaoService.mover(alunoId, programacaoId, -1);
        return voltar(alunoId);
    }

    @PostMapping("/{programacaoId}/descer")
    public String descer(@PathVariable Long alunoId, @PathVariable Long programacaoId) {
        programacaoService.mover(alunoId, programacaoId, 1);
        return voltar(alunoId);
    }

    private static String voltar(Long alunoId) {
        return "redirect:/admin/alunos/" + alunoId + "/treinos";
    }
}
