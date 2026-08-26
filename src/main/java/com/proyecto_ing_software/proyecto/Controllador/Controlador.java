package com.proyecto_ing_software.proyecto.Controllador;

import com.proyecto_ing_software.proyecto.Reservacion;
import com.proyecto_ing_software.proyecto.ReservationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class Controlador {

    @Autowired
    private ReservationService reservationService;

    // 1. LEER: Mostrar panel principal con lista de reservaciones
    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("reservations", reservationService.getAll());
        return "index";
    }

    // 2. CREAR: Mostrar formulario vacío
    @GetMapping("/reservacion")
    public String showCreateForm(Model model) {
        model.addAttribute("reservation", new Reservacion());
        return "reservacion";
    }

    // 3. ACTUALIZAR: Mostrar formulario con datos cargados
    @GetMapping("/reservacion/editar/{folio}")
    public String showEditForm(@PathVariable String folio, Model model) {
        model.addAttribute("reservation", reservationService.getByFolio(folio));
        return "reservacion";
    }

    // 4. GUARDAR: Procesa el formulario (Crear o Editar)
    @PostMapping("/reservacion/guardar")
    public String saveReservation(@ModelAttribute Reservacion reservation) {
        reservationService.saveOrUpdate(reservation);
        return "redirect:/";
    }

    // 5. ELIMINAR
    @GetMapping("/reservacion/eliminar/{folio}")
    public String deleteReservation(@PathVariable String folio) {
        reservationService.delete(folio);
        return "redirect:/";
    }
}