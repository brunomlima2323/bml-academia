package com.bml.academia.controller.admin;

import com.bml.academia.service.DashboardService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Painel inicial do administrador: indicadores, pendências e atalhos para as telas de gestão.
 */
@Controller
@RequestMapping("/admin")
public class AdminDashboardController {

    /** Ex.: "quarta-feira, 02/12/2026". */
    private static final DateTimeFormatter DATA_POR_EXTENSO =
            DateTimeFormatter.ofPattern("EEEE, dd/MM/yyyy", Locale.of("pt", "BR"));

    private final DashboardService dashboardService;

    public AdminDashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public String dashboard(Model model) {
        model.addAttribute("painel", dashboardService.montarPainel());
        model.addAttribute("hoje", LocalDate.now().format(DATA_POR_EXTENSO));
        return "admin/dashboard";
    }
}
