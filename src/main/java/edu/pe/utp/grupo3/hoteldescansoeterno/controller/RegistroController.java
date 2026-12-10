package edu.pe.utp.grupo3.hoteldescansoeterno.controller;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import edu.pe.utp.grupo3.hoteldescansoeterno.dto.HuespedDTO;
import edu.pe.utp.grupo3.hoteldescansoeterno.exception.ReglaNegocioException;
import edu.pe.utp.grupo3.hoteldescansoeterno.service.ClienteService;

import java.util.stream.Collectors;


@Controller
public class RegistroController {

    @Autowired private ClienteService clienteService;

    @GetMapping("/registro")
    public String formulario(Authentication auth, Model model) {
       
        if (auth != null && auth.isAuthenticated()
                && !(auth instanceof AnonymousAuthenticationToken)) {
            return "redirect:/reservar";
        }
        
        if (!model.containsAttribute("huesped")) {
            model.addAttribute("huesped", new HuespedDTO());
        }
        return "registro";
    }

    @PostMapping("/registro")
    public String registrar(
            @Valid @ModelAttribute("huesped") HuespedDTO dto,
            BindingResult result,
            @RequestParam(name = "username", defaultValue = "") String username,
            @RequestParam(name = "password", defaultValue = "") String password,
            @RequestParam(name = "confirmarPassword", defaultValue = "") String confirmarPassword,
            RedirectAttributes redirectAttrs) {

      
        redirectAttrs.addFlashAttribute("huesped", dto);
        redirectAttrs.addFlashAttribute("username", username);

        if (result.hasErrors()) {
            String errores = result.getFieldErrors().stream()
                .map(e -> e.getDefaultMessage())
                .collect(Collectors.joining(". "));
            redirectAttrs.addFlashAttribute("mensajeError", errores);
            return "redirect:/registro";
        }

        try {
            clienteService.registrar(dto, username, password, confirmarPassword);
        } catch (ReglaNegocioException ex) {
            redirectAttrs.addFlashAttribute("mensajeError", ex.getMessage());
            return "redirect:/registro";
        }

        return "redirect:/login?registrado";
    }
}
