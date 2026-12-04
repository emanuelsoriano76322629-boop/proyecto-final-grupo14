package com.stepmatch.controller;

import com.stepmatch.model.Zapatilla;
import com.stepmatch.service.ZapatillaService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class InicioController {

    private final ZapatillaService zapatillaService;

    @GetMapping("/")
    public String inicio(Model model) {
        model.addAttribute("parejasPosibles", zapatillaService.contarParejasPosibles());
        model.addAttribute("totalDisponibles", zapatillaService.contarPorEstado(Zapatilla.DISPONIBLE));
        return "inicio";
    }
}
