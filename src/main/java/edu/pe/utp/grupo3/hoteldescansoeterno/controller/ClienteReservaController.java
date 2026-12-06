package edu.pe.utp.grupo3.hoteldescansoeterno.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import edu.pe.utp.grupo3.hoteldescansoeterno.dto.HabitacionDTO;
import edu.pe.utp.grupo3.hoteldescansoeterno.dto.ReservaDTO;
import edu.pe.utp.grupo3.hoteldescansoeterno.exception.RecursoNoEncontradoException;
import edu.pe.utp.grupo3.hoteldescansoeterno.exception.ReglaNegocioException;
import edu.pe.utp.grupo3.hoteldescansoeterno.model.Huesped;
import edu.pe.utp.grupo3.hoteldescansoeterno.service.ClienteService;
import edu.pe.utp.grupo3.hoteldescansoeterno.service.HabitacionService;
import edu.pe.utp.grupo3.hoteldescansoeterno.service.ReservaService;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;


@Controller
public class ClienteReservaController {

    @Autowired private ClienteService    clienteService;
    @Autowired private ReservaService    reservaService;
    @Autowired private HabitacionService habitacionService;

    
    @GetMapping("/reservar")
    public String reservar(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()
                || auth instanceof AnonymousAuthenticationToken) {
            return "redirect:/login";
        }
        boolean personal = auth.getAuthorities().stream().anyMatch(a ->
            a.getAuthority().equals("ROLE_ADMIN")
            || a.getAuthority().equals("ROLE_RECEPCIONISTA"));
        return personal ? "redirect:/reservas" : "redirect:/mis-reservas";
    }

    @GetMapping("/mis-reservas")
    public String misReservas(Authentication auth, Model model) {
        Huesped huesped = clienteService.huespedDe(auth.getName());

        model.addAttribute("activePage",              "mis-reservas");
        model.addAttribute("nombreHuesped",           huesped.getNombreCompleto());
        model.addAttribute("reservas",                reservaService.listarPorHuesped(huesped.getId()));
        model.addAttribute("habitacionesDisponibles", habitacionService.listarDisponibles());
        return "mis-reservas";
    }

    @PostMapping("/mis-reservas/registrar")
    public String registrar(
            Authentication auth,
            @RequestParam(name = "habitacionId", required = false) Long habitacionId,
            @RequestParam(name = "fechaEntrada", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaEntrada,
            @RequestParam(name = "fechaSalida", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaSalida,
            @RequestParam(name = "observaciones", defaultValue = "") String observaciones,
            RedirectAttributes redirectAttrs) {

        
        Huesped huesped = clienteService.huespedDe(auth.getName());

        if (habitacionId == null || fechaEntrada == null || fechaSalida == null) {
            redirectAttrs.addFlashAttribute("mensajeError",
                "Selecciona una habitación y las fechas de entrada y salida.");
            return "redirect:/mis-reservas";
        }
        if (observaciones.length() > 300) {
            redirectAttrs.addFlashAttribute("mensajeError",
                "Las observaciones no pueden superar los 300 caracteres.");
            return "redirect:/mis-reservas";
        }

        try {
           
            int noches = (int) ChronoUnit.DAYS.between(fechaEntrada, fechaSalida);
            HabitacionDTO hab = habitacionService.buscarPorId(habitacionId);

            ReservaDTO dto = new ReservaDTO();
            dto.setHuespedId(huesped.getId());
            dto.setHabitacionId(habitacionId);
            dto.setFechaEntrada(fechaEntrada);
            dto.setFechaSalida(fechaSalida);
            dto.setNoches(noches);
            dto.setTotal(noches * hab.getPrecio());
            dto.setEstado("Pendiente");
            dto.setObservaciones(observaciones.trim());

          
            reservaService.registrar(dto);
            redirectAttrs.addFlashAttribute("mensajeExito",
                "Reserva registrada correctamente. Quedó en estado Pendiente.");
        } catch (ReglaNegocioException | RecursoNoEncontradoException ex) {
            redirectAttrs.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/mis-reservas";
    }
}
