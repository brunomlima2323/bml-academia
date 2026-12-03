package com.bml.academia.controller.aluno;

import com.bml.academia.service.ProgressoAlunoService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.security.Principal;

/**
 * Progresso do aluno: números, frequência semanal e histórico de treinos finalizados.
 */
@Controller
@RequestMapping("/aluno/progresso")
public class AlunoProgressoController {

    private final ProgressoAlunoService progressoService;

    public AlunoProgressoController(ProgressoAlunoService progressoService) {
        this.progressoService = progressoService;
    }

    @GetMapping
    public String progresso(@RequestParam(defaultValue = "0") int page, Principal principal, Model model) {
        model.addAttribute("progresso", progressoService.progresso(principal.getName()));
        model.addAttribute("historico", progressoService.historico(principal.getName(), page));
        return "aluno/progresso";
    }

    @GetMapping("/{execucaoId}")
    public String detalhe(@PathVariable Long execucaoId, Principal principal, Model model) {
        model.addAttribute("detalhe", progressoService.detalhe(principal.getName(), execucaoId));
        return "aluno/historico-detalhe";
    }
}
