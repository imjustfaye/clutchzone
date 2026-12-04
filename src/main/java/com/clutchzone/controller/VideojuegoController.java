package com.clutchzone.controller;

import com.clutchzone.repository.VideojuegoRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Consulta pública del catálogo (SDD-10): cualquier persona ve los juegos activos. */
@Controller
public class VideojuegoController {

    private final VideojuegoRepository videojuegoRepository;

    public VideojuegoController(VideojuegoRepository videojuegoRepository) {
        this.videojuegoRepository = videojuegoRepository;
    }

    @GetMapping("/videojuegos")
    public String listarActivos(Model model) {
        model.addAttribute("videojuegos", videojuegoRepository.findByActivoTrueOrderByNombreAsc());
        return "videojuegos";
    }
}
