package com.proyecto_ing_software.proyecto.Controllador;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import com.proyecto_ing_software.proyecto.Reservacion;
import com.proyecto_ing_software.proyecto.ReservationService;
import com.proyecto_ing_software.proyecto.models.Habitaciones;
import com.proyecto_ing_software.proyecto.models.Hoteles;
import com.proyecto_ing_software.proyecto.models.Tipos_Habitacion;
import com.proyecto_ing_software.proyecto.repository.HabitacionesRepository;
import com.proyecto_ing_software.proyecto.repository.HotelesRepository;
import com.proyecto_ing_software.proyecto.repository.TiposHabitacionRepository;

@Controller 
public class Controller_gui {

    @Autowired
    private ReservationService reservationService;

    @Autowired 
    private HotelesRepository hotelesRepo;

    @Autowired
    private TiposHabitacionRepository tiposRepo;

    @Autowired 
    private HabitacionesRepository habitacionesRepo;

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("reservations", reservationService.getAll());
        return "index";
    }

    @GetMapping("/reservacion")
    public String showCreateForm(Model model) {
        model.addAttribute("reservation", new Reservacion());
        return "reservacion";
    }

    @GetMapping("/reservacion/editar/{folio}")
    public String showEditForm(@PathVariable String folio, Model model) {
        model.addAttribute("reservation", reservationService.getByFolio(folio));
        return "reservacion";
    }

    @PostMapping("/reservacion/guardar")
    public String saveReservation(@ModelAttribute Reservacion reservation) {
        reservationService.saveOrUpdate(reservation);
        return "redirect:/";
    }

    @GetMapping("/reservacion/eliminar/{folio}")
    public String deleteReservation(@PathVariable String folio) {
        reservationService.delete(folio);
        return "redirect:/";
    }

    @GetMapping("/hoteles")
    public String hoteles(Model model){
        model.addAttribute("listaHoteles", hotelesRepo.findAll());
        return "hoteles";
    }

    @GetMapping("/habitaciones")
    public String habitaciones(Model model){
        model.addAttribute("listaHabitaciones", habitacionesRepo.findAll());
        return "habitaciones";
    }

    @GetMapping("/tipos-habitacion")
    public String tipos_habitaciones(Model model){
        model.addAttribute("listaTipos", tiposRepo.findAll());
        return "tipos_habitaciones";
    }

    @GetMapping("/hoteles/nuevo")
    public String nuevo_hotel (Model model){
        model.addAttribute("hotel", new Hoteles());
        return "nuevo-hotel";
    }
    @PostMapping("hoteles/guardar")
    public String guardarHotel(@ModelAttribute Hoteles hotelNuevo){
        hotelesRepo.save(hotelNuevo);
        return "redirect:/hoteles";
    }
    @GetMapping("/hoteles/eliminar/{idHotel}")
    public String eliminarHotel(@PathVariable int idHotel){
        hotelesRepo.deleteById(idHotel);
        return "redirect:/hoteles";
    }
    @GetMapping("/hoteles/editar/{idHotel}")
    public String editarHotel(@PathVariable Integer idHotel, Model model){
        //Primero encontrarlo
        Hoteles hotelEncontrado = hotelesRepo.findById(idHotel).orElse(null);
        model.addAttribute("hotel", hotelEncontrado);
        return ("nuevo-hotel");
    }

    @GetMapping("/habitaciones/nueva")
    public String nuevaHabitacion(Model model){
        model.addAttribute("habitacion", new Habitaciones());
        model.addAttribute("listaHoteles", hotelesRepo.findAll());
        model.addAttribute("listaTipos", tiposRepo.findAll());
        return "nueva-habitacion";
    }
    @PostMapping("/habitaciones/guardar")
    public String guardarHabitacion(@ModelAttribute Habitaciones nuevaHabitacion){
        habitacionesRepo.save(nuevaHabitacion);
        return "redirect:/habitaciones";
    }

    @GetMapping("/habitaciones/editar/{idHotel}")
    public String editarHabitacion(@PathVariable Integer idHotel, Model model){
        Habitaciones habitacion = habitacionesRepo.findById(idHotel).orElse(null);
        model.addAttribute("habitacion", habitacion);
        model.addAttribute("listaHoteles", hotelesRepo.findAll());
        model.addAttribute("listaTipos", tiposRepo.findAll());
        return "nueva-habitacion";
    }

    @GetMapping("/habitaciones/eliminar/{idHotel}")
    public String eliminarHabitacion(@PathVariable Integer idHotel){
        habitacionesRepo.deleteById(idHotel);
        return "redirect:/habitaciones";
    }

    @GetMapping("/tipos/nuevo")
    public String nuevoTipoHabitacion(Model model){
        model.addAttribute("tipo", new Tipos_Habitacion());
        return "nuevo-tipo";
    }

    @PostMapping("/tipos/guardar")
    public String guardarTipo(@ModelAttribute Tipos_Habitacion tipoNuevo){
        tiposRepo.save(tipoNuevo);
        return "redirect:/tipos-habitacion";
    }

    @GetMapping("/tipos/eliminar/{idHotel}")
    public String eliminarTipo(@PathVariable Integer idHotel){
        tiposRepo.deleteById(idHotel);
        return "redirect:/tipos-habitacion";
    }

    @GetMapping("/tipos/editar/{idHotel}")
    public String editarTipo(@PathVariable Integer idHotel, Model model){
        Tipos_Habitacion tipoNuevo = tiposRepo.findById(idHotel).orElse(null);
        model.addAttribute("tipo", tipoNuevo);
        return "nuevo-tipo";
    }

}
