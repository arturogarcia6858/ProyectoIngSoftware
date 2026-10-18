package com.proyecto_ing_software.proyecto.Controllador;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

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
        model.addAttribute("listaHoteles", hotelesRepo.findByActivo(true));
        return "hoteles";
    }

    @GetMapping("/habitaciones")
    public String habitaciones(Model model){
        model.addAttribute("listaHabitaciones", habitacionesRepo.findAllActiveHotelsHabitaciones());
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
        Hoteles hotelEncontrado = hotelesRepo.findById(idHotel).orElse(null);
        hotelEncontrado.setActivo(false);
        hotelesRepo.save(hotelEncontrado);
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
        model.addAttribute("listaHoteles", hotelesRepo.findByActivo(true));
        model.addAttribute("listaTipos", tiposRepo.findAll());
        return "nueva-habitacion";
    }
    @PostMapping("/habitaciones/guardar")
    public String guardarHabitacion(@ModelAttribute Habitaciones habitacion, RedirectAttributes redirectAttributes) {
        try {
            // 1. Obtenemos el ID del hotel asociado a la habitación
            Integer idHotel = habitacion.getHotel().getId(); // Asegúrate que sea .getId() según tu modelo Hoteles

            // 2. Limpiamos el número por si el usuario ya escribió el prefijo o solo puso los dígitos
            String numeroPuro = habitacion.getNumero().replaceAll("^H\\d+-", "");

            // 3. Construimos el formato personalizado: H{idHotel}-{numero}
            String numeroPersonalizado = "H" + idHotel + "-" + numeroPuro;
            habitacion.setNumero(numeroPersonalizado);

            // 4. Guardamos en la base de datos (la base de datos rechazará si choca con el UniqueConstraint)
            habitacionesRepo.save(habitacion);

            redirectAttributes.addFlashAttribute("exito", "Habitación registrada exitosamente como " + numeroPersonalizado);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error: Ya existe una habitación con ese número en este hotel.");
            return "redirect:/habitaciones/nueva";
        }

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

    @GetMapping("/tipos/eliminar/{id}")
    public String eliminarTipoHabitacion(@PathVariable("id") Integer idTipo, RedirectAttributes redirectAttributes) {

        // 1. Validamos si está siendo utilizado por alguna habitación
        boolean estaEnUso = habitacionesRepo.existsByTipoHabitacionEspecifico(idTipo);

        if (estaEnUso) {
            // Mensaje de advertencia cuando no se puede borrar
            redirectAttributes.addFlashAttribute("error", "No se puede eliminar este tipo de habitación porque ya está siendo utilizado por una o más habitaciones.");
        } else {
            // Mensaje de confirmación cuando se borra con éxito
            tiposRepo.deleteById(idTipo);
            redirectAttributes.addFlashAttribute("exito", "El tipo de habitación se ha eliminado correctamente.");
        }

        return "redirect:/tipos-habitacion";
    }

    @GetMapping("/tipos/editar/{idHotel}")
    public String editarTipo(@PathVariable Integer idHotel, Model model){
        Tipos_Habitacion tipoNuevo = tiposRepo.findById(idHotel).orElse(null);
        model.addAttribute("tipo", tipoNuevo);
        return "nuevo-tipo";
    }
    @GetMapping("/habitaciones/disponibles")
    public String consultarHabitacionesDisponibles(Model model) {
        // Obtenemos los resultados filtrados desde la base de datos
        model.addAttribute("listaDisponibles", habitacionesRepo.findHabitacionesDisponibles());
        return "consultas-disponibles"; // Nombre de la vista HTML
    }

    @GetMapping("/consultas/habitaciones-por-hotel")
    public String consultarHabitacionesPorHotel(Model model) {
        model.addAttribute("listaHabitacionesHotel", habitacionesRepo.findAllHabitacionesConDetalles());
        return "consultas-habitaciones-hotel"; // Nombre de la nueva vista HTML
    }

    @GetMapping("/consultas/precio-rango")
    public String consultarPorRangoPrecio(
            @RequestParam(required = false) Double precioMin,
            @RequestParam(required = false) Double precioMax,
            Model model) {

        boolean busquedaRealizada = (precioMin != null && precioMax != null);
        if (busquedaRealizada) {
            model.addAttribute("listaHabitaciones", habitacionesRepo.findByPrecioRango(precioMin, precioMax));
        }
        model.addAttribute("precioMin", precioMin);
        model.addAttribute("precioMax", precioMax);
        model.addAttribute("busquedaRealizada", busquedaRealizada);
        return "consultas-precio-rango";
    }

    @GetMapping("/consultas/hoteles-conteo")
    public String consultarHotelesConteo(Model model) {
        model.addAttribute("listaConteo", hotelesRepo.findHotelesConConteoHabitaciones());
        return "consultas-hoteles-conteo";
    }

    @GetMapping("/consultas/mantenimiento")
    public String consultarMantenimiento(Model model) {
        model.addAttribute("listaMantenimiento", habitacionesRepo.findByEstado("Mantenimiento"));
        return "consultas-mantenimiento";
    }
}
