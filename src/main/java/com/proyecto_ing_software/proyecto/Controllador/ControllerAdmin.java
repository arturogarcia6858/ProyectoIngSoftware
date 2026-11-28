package com.proyecto_ing_software.proyecto.Controllador;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.proyecto_ing_software.proyecto.dto.ReservacionFormDTO;
import com.proyecto_ing_software.proyecto.models.ConversacionUsuario;
import com.proyecto_ing_software.proyecto.models.Habitaciones;
import com.proyecto_ing_software.proyecto.models.Hoteles;
import com.proyecto_ing_software.proyecto.models.Pago;
import com.proyecto_ing_software.proyecto.models.PagoEfectivo;
import com.proyecto_ing_software.proyecto.models.PagoTarjeta;
import com.proyecto_ing_software.proyecto.models.PagoTransferencia;
import com.proyecto_ing_software.proyecto.models.Reservacion;
import com.proyecto_ing_software.proyecto.models.Tipos_Habitacion;
import com.proyecto_ing_software.proyecto.models.Usuario;
import com.proyecto_ing_software.proyecto.repository.ConversacionUsuarioRepository;
import com.proyecto_ing_software.proyecto.repository.HabitacionesRepository;
import com.proyecto_ing_software.proyecto.repository.HotelesRepository;
import com.proyecto_ing_software.proyecto.repository.PagosRepo;
import com.proyecto_ing_software.proyecto.repository.ReservacionRepository;
import com.proyecto_ing_software.proyecto.repository.TiposHabitacionRepository;
import com.proyecto_ing_software.proyecto.repository.UsuarioRepository;
import com.proyecto_ing_software.proyecto.services.CotizadorService;
import com.proyecto_ing_software.proyecto.services.EmailService;

@Controller
public class ControllerAdmin {

    @Autowired
    private ReservacionRepository reservacionRepo;

    @Autowired
    private HotelesRepository hotelesRepo;

    @Autowired
    private TiposHabitacionRepository tiposRepo;

    @Autowired
    private HabitacionesRepository habitacionesRepo;

    @Autowired
    private PagosRepo pagoRepo;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private com.proyecto_ing_software.proyecto.repository.RolRepository rolRepository;

    @Autowired
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    @Autowired
    private ConversacionUsuarioRepository conversacionUsuarioRepository;

    @Autowired
    private EmailService emailService;

    @Autowired
    private CotizadorService cotizadorService;

    @GetMapping("/administracion")
    public String inicio() {
        return "redirect:/administracion/index";
    }

    @GetMapping("/administracion/index")
    public String index(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size,
            @RequestParam(required = false) String q,
            Model model) {

        String filtro = (q != null) ? q.trim() : "";
        Page<Reservacion> pagina = reservacionRepo.buscarPaginadas(filtro, PageRequest.of(page, size));

        model.addAttribute("reservations", pagina.getContent());
        model.addAttribute("pagina", pagina);
        model.addAttribute("q", filtro);
        return "index";
    }

    @GetMapping("/administracion/reservacion")
    public String showCreateForm(Model model) {
        ReservacionFormDTO reservationForm = new ReservacionFormDTO();
        model.addAttribute("reservationForm", reservationForm);
        model.addAttribute("hoteles", hotelesRepo.findByActivo(true));

        List<Tipos_Habitacion> tipos = tiposRepo.findAll();
        model.addAttribute("listaTipos", tipos != null ? tipos : new ArrayList<>());

        return "reservacion";
    }

    @GetMapping("/administracion/reservacion/editar/{folio}")
    public String showEditForm(@PathVariable String folio, Model model) {
        // 1. Buscar la reservación existente
        Reservacion reservacion = reservacionRepo.findByFolio(folio);
        if (reservacion == null) {
            throw new RuntimeException("Reservación no encontrada con folio: " + folio);
        }

        // 2. Mapear todos los datos al DTO
        ReservacionFormDTO form = new ReservacionFormDTO();
        form.setFolio(reservacion.getFolio());
        form.setNombreHuesped(reservacion.getNombreHuesped());
        form.setTelefonoHuesped(reservacion.getTelefonoHuesped());
        form.setCorreoHuesped(reservacion.getCorreoHuesped());

        // Fechas de estancia
        form.setFechaLlegada(reservacion.getFechaLlegada());
        form.setFechaSalida(reservacion.getFechaSalida());

        form.setNoches(reservacion.getNoches());
        form.setAdultos(reservacion.getAdultos());
        form.setNinos(reservacion.getNinos());

        // Hotel
        if (reservacion.getHotel() != null) {
            form.setIdHotel(reservacion.getHotel().getId());
        }

        // Habitación y Tipo de Habitación
        if (reservacion.getHabitacion() != null) {
            form.setHabitacion(reservacion.getHabitacion().getId_habitacion()); // ID numérico de la habitación

            if (reservacion.getHabitacion().getTipoHabitacion() != null) {
                form.setIdTipoHabitacion(reservacion.getHabitacion().getTipoHabitacion().getId_tipo());
            }
        }

        form.setNotasPeticiones(reservacion.getNotasPeticiones());
        form.setTarifaNoche(reservacion.getTarifaNoche());
        form.setTotal(reservacion.getTotal());
        form.setPendiente(reservacion.getPendiente());
        form.setEstatusPago(reservacion.getEstatusPago());

        // 3. Enviar al modelo
        model.addAttribute("reservationForm", form);
        model.addAttribute("hoteles", hotelesRepo.findByActivo(true));

        List<Tipos_Habitacion> tipos = tiposRepo.findAll();
        model.addAttribute("listaTipos", tipos != null ? tipos : new ArrayList<>());

        return "reservacion";
    }

    @PostMapping("/administracion/reservacion/guardar")
    public String guardarReservacion(@ModelAttribute("reservationForm") ReservacionFormDTO form) {
        // 1. Buscar si ya existe una reservación con ese folio
        Reservacion reservacion = reservacionRepo.findByFolio(form.getFolio());

        Habitaciones habitacionAntigua = null;

        if (reservacion == null) {
            // NUEVA RESERVACIÓN
            reservacion = new Reservacion();
            reservacion.setFolio(form.getFolio());
            reservacion.setFechaCreacion(LocalDateTime.now());
        } else {
            // EDICIÓN DE RESERVACIÓN
            habitacionAntigua = reservacion.getHabitacion();
        }

        // 2. Mapear datos básicos de la reservación
        reservacion.setNombreHuesped(form.getNombreHuesped());
        reservacion.setTelefonoHuesped(form.getTelefonoHuesped());
        reservacion.setCorreoHuesped(form.getCorreoHuesped());
        reservacion.setFechaLlegada(form.getFechaLlegada());
        reservacion.setFechaSalida(form.getFechaSalida());
        reservacion.setNoches(form.getNoches());
        reservacion.setAdultos(form.getAdultos());
        reservacion.setNinos(form.getNinos());
        reservacion.setNotasPeticiones(form.getNotasPeticiones());

        reservacion.setTarifaNoche(form.getTarifaNoche());

        reservacion.setEstatusPago(form.getEstatusPago());

        // 3. Asociar Hotel y Habitación
        if (form.getIdHotel() != null) {
            Hoteles hotel = hotelesRepo.findById(form.getIdHotel()).orElse(null);
            reservacion.setHotel(hotel);
        }

        Habitaciones habitacionNueva = null;
        if (form.getHabitacion() != null) {
            habitacionNueva = habitacionesRepo.findById(form.getHabitacion()).orElse(null);
            reservacion.setHabitacion(habitacionNueva);
        }

        // 5. Guardar la reservación primero para tenerla persistida
        if (reservacion.getHabitacion() != null && reservacion.getHabitacion().getTipoHabitacion() != null) {
            double totalDinamico = cotizadorService.calcularTotalEstancia(
                    reservacion.getFechaLlegada(),
                    reservacion.getFechaSalida(),
                    reservacion.getHabitacion().getTipoHabitacion().getId_tipo(),
                    reservacion.getHabitacion().getTipoHabitacion().getPrecioBase());

            // Respetar lo que el cliente ya haya abonado previamente
            double abonado = (form.getTotal() != null && form.getPendiente() != null)
                    ? (form.getTotal() - form.getPendiente())
                    : 0.0;

            reservacion.setTotal(totalDinamico);
            reservacion.setPendiente(Math.max(0.0, totalDinamico - abonado));
        }
        reservacionRepo.save(reservacion);
        emailService.enviarCorreoConfirmacion(reservacion.getCorreoHuesped(), reservacion);

        // 6. === PROCESAMIENTO DE PAGOS POLIMÓRFICOS ===
        if (form.getMetodoPago() != null && !form.getMetodoPago().isEmpty() && form.getMonto() != null
                && form.getMonto() > 0) {
            String metodo = form.getMetodoPago().toLowerCase();
            Pago pago = null; // Asumiendo tu clase base polimórfica (ajusta el nombre si es distinto)

            if (metodo.contains("efectivo")) {
                PagoEfectivo efectivo = new PagoEfectivo();
                efectivo.setMonto(form.getMonto());
                efectivo.setMontoRecibido(form.getMontoRecibido());
                efectivo.setCambio(form.getCambio());
                pago = efectivo;
            } else if (metodo.contains("tarjeta")) {
                PagoTarjeta tarjeta = new PagoTarjeta();
                tarjeta.setMonto(form.getMonto());
                tarjeta.setTerminacionTarjeta(form.getTerminacionTarjeta());
                tarjeta.setTipoTarjeta(form.getTipoTarjeta());
                tarjeta.setCodigoAutorizacion(form.getCodigoAutorizacion());
                pago = tarjeta;
            } else if (metodo.contains("transferencia")) {
                PagoTransferencia transferencia = new PagoTransferencia();
                transferencia.setMonto(form.getMonto());
                transferencia.setBancoOrigen(form.getBancoOrigen());
                transferencia.setClaveRastreo(form.getClaveRastreo());
                pago = transferencia;
            }

            if (pago != null) {
                pago.setReservacion(reservacion); // Asegura la relación con la reservación
                pagoRepo.save(pago); // Guarda usando tu repositorio de pagos correspondiente
            }
        }

        return "redirect:/administracion/index";
    }

    @GetMapping("/administracion/reservacion/eliminar/{folio}")
    public String deleteReservation(@PathVariable String folio) {
        // 1. Buscar la reservación por su folio
        Reservacion reservacion = reservacionRepo.findByFolio(folio);
        reservacionRepo.delete(reservacion);

        // 3. Redireccionar al listado principal
        return "redirect:/administracion/index";
    }

    @GetMapping("/administracion/hoteles")
    public String hoteles(Model model) {
        model.addAttribute("listaHoteles", hotelesRepo.findAll());
        return "hoteles";
    }

    @GetMapping("/administracion/habitaciones")
    public String habitaciones(Model model) {
        model.addAttribute("listaHabitaciones", habitacionesRepo.findAllActiveHotelsHabitaciones());
        return "habitaciones";
    }

    @GetMapping("/administracion/tipos-habitacion")
    public String tipos_habitaciones(Model model) {
        model.addAttribute("listaTipos", tiposRepo.findAll());
        return "tipos_habitaciones";
    }

    @GetMapping("/administracion/hoteles/nuevo")
    public String nuevo_hotel(Model model) {
        model.addAttribute("hotel", new Hoteles());
        return "nuevo-hotel";
    }

    @PostMapping("hoteles/guardar")
    public String guardarHotel(@ModelAttribute Hoteles hotel, RedirectAttributes redirectAttributes, Model model) {
        System.out.println("hotel: " + hotel.getName());

        // 1. Validar formato de exactamente 10 dígitos numéricos para el teléfono
        if (hotel.getTelefono() == null || !hotel.getTelefono().matches("^[0-9]{10}$")) {
            model.addAttribute("error", "Error: El teléfono debe contener estrictamente 10 dígitos numéricos.");
            model.addAttribute("hotel", hotel);
            return "nuevo-hotel"; // Retorno directo para mantener el modelo
        }

        boolean esNuevo = (hotel.getId() == null);

        if (esNuevo) {
            // Validaciones para creación
            if (hotelesRepo.existsByName(hotel.getName())) {
                model.addAttribute("error", "Error: Ya existe otro hotel registrado con este nombre.");
                model.addAttribute("hotel", hotel);
                return "nuevo-hotel";
            }
            if (hotelesRepo.existsByEmail(hotel.getEmail())) {
                model.addAttribute("error", "Error: Este correo electrónico ya está asociado a otro hotel.");
                model.addAttribute("hotel", hotel);
                return "nuevo-hotel";
            }
            if (hotelesRepo.existsByTelefono(hotel.getTelefono())) {
                model.addAttribute("error", "Error: Este número de teléfono ya está registrado en otro hotel.");
                model.addAttribute("hotel", hotel);
                return "nuevo-hotel";
            }
        } else {
            // Validaciones para EDICIÓN
            if (hotelesRepo.existsByNombreAndIdNot(hotel.getName(), hotel.getId())) {
                model.addAttribute("error", "Error: El nombre ingresado ya pertenece a otro hotel.");
                model.addAttribute("hotel", hotel);
                return "nuevo-hotel"; // Retornamos la vista directamente (o tu vista de edición si es distinta)
            }
            if (hotelesRepo.existsByEmailAndIdNot(hotel.getEmail(), hotel.getId())) {
                model.addAttribute("error", "Error: El correo electrónico ya pertenece a otro hotel.");
                model.addAttribute("hotel", hotel);
                return "nuevo-hotel";
            }
            if (hotelesRepo.existsByTelefonoAndIdNot(hotel.getTelefono(), hotel.getId())) {
                model.addAttribute("error", "Error: El número de teléfono ya pertenece a otro hotel.");
                model.addAttribute("hotel", hotel);
                return "nuevo-hotel";
            }
        }

        // Éxito: aquí sí usamos redirectAttributes porque redireccionamos a otra URL
        hotelesRepo.save(hotel);
        redirectAttributes.addFlashAttribute("exito", "Hotel guardado correctamente.");
        return "redirect:/administracion/hoteles";
    }

    @GetMapping("/administracion/hoteles/eliminar/{idHotel}")
    public String eliminarHotel(@PathVariable int idHotel, RedirectAttributes redirectAttributes, Model model) {
        boolean tieneHabitaciones = habitacionesRepo.existsByHotelIdEspecifico(idHotel);
        if (tieneHabitaciones) {
            model.addAttribute("error",
                    "No se puede eliminar este hotel porque todavía tiene habitaciones asociadas.");
        } else {
            hotelesRepo.deleteById(idHotel);
            model.addAttribute("exito", "El hotel se ha eliminado correctamente.");
        }
        return "redirect:/administracion/hoteles";
    }

    @GetMapping("/administracion/hoteles/editar/{idHotel}")
    public String editarHotel(@PathVariable Integer idHotel, Model model) {
        // Primero encontrarlo
        Hoteles hotelEncontrado = hotelesRepo.findById(idHotel).orElse(null);
        model.addAttribute("hotel", hotelEncontrado);
        return ("nuevo-hotel");
    }

    @GetMapping("/administracion/habitaciones/nueva")
    public String nuevaHabitacion(Model model) {
        model.addAttribute("habitacion", new Habitaciones());
        model.addAttribute("listaHoteles", hotelesRepo.findByActivo(true));
        model.addAttribute("listaTipos", tiposRepo.findAll());
        List<Integer> pisos = List.of(1, 2, 3, 4, 5);
        model.addAttribute("listaPisos", pisos);
        return "nueva-habitacion";
    }

    @PostMapping("/administracion/habitaciones/guardar")
    public String guardarHabitacion(@ModelAttribute Habitaciones habitacion, Model model) {
        try {
            // 1. Obtenemos el ID del hotel asociado a la habitación
            Integer idHotel = habitacion.getHotel().getId(); // Asegúrate que sea .getId() según tu modelo Hoteles

            // 2. Limpiamos el número por si el usuario ya escribió el prefijo o solo puso
            // los dígitos
            String numeroPuro = habitacion.getNumero().replaceAll("^H\\d+-", "");

            // 3. Construimos el formato personalizado: H{idHotel}-{numero}
            String numeroPersonalizado = "H" + idHotel + "-" + numeroPuro;
            habitacion.setNumero(numeroPersonalizado);

            // 4. Guardamos en la base de datos (la base de datos rechazará si choca con el
            // UniqueConstraint)
            habitacionesRepo.save(habitacion);

        } catch (Exception e) {
            model.addAttribute("error",
                    "Error: Ya existe una habitación con ese número en este hotel.");
            model.addAttribute("habitacion", habitacion);
            model.addAttribute("listaHoteles", hotelesRepo.findByActivo(true));
            model.addAttribute("listaTipos", tiposRepo.findAll());
            List<Integer> pisos = List.of(1, 2, 3, 4, 5);
            model.addAttribute("listaPisos", pisos);
            return "nueva-habitacion";
        }
        model.addAttribute("exito",
                "Habitación registrada exitosamente");
        return "redirect:/administracion/habitaciones";
    }

    @GetMapping("/administracion/habitaciones/editar/{idHotel}")
    public String editarHabitacion(@PathVariable Integer idHotel, Model model) {
        Habitaciones habitacion = habitacionesRepo.findById(idHotel).orElse(null);
        model.addAttribute("habitacion", habitacion);
        model.addAttribute("listaHoteles", hotelesRepo.findAll());
        model.addAttribute("listaTipos", tiposRepo.findAll());
        List<Integer> pisos = List.of(1, 2, 3, 4, 5);
        model.addAttribute("listaPisos", pisos);
        return "nueva-habitacion";
    }

    @GetMapping("/administracion/habitaciones/eliminar/{idHotel}")
    public String eliminarHabitacion(@PathVariable Integer idHotel) {
        habitacionesRepo.deleteById(idHotel);
        return "redirect:/administracion/habitaciones";
    }

    @GetMapping("/administracion/tipos/nuevo")
    public String nuevoTipoHabitacion(Model model) {
        model.addAttribute("tipo", new Tipos_Habitacion());
        return "nuevo-tipo";
    }

    @PostMapping("/administracion/tipos/guardar")
    public String guardarTipo(@ModelAttribute Tipos_Habitacion tipoNuevo) {
        tiposRepo.save(tipoNuevo);
        return "redirect:/administracion/tipos-habitacion";
    }

    @GetMapping("/administracion/tipos/eliminar/{id}")
    public String eliminarTipoHabitacion(@PathVariable("id") Integer idTipo, RedirectAttributes redirectAttributes) {

        // 1. Validamos si está siendo utilizado por alguna habitación
        boolean estaEnUso = habitacionesRepo.existsByTipoHabitacionEspecifico(idTipo);

        if (estaEnUso) {
            // Mensaje de advertencia cuando no se puede borrar
            redirectAttributes
                    .addFlashAttribute("error",
                            "No se puede eliminar este tipo de habitación porque ya está siendo utilizado por una o más habitaciones.");
        } else {
            // Mensaje de confirmación cuando se borra con éxito
            tiposRepo.deleteById(idTipo);
            redirectAttributes
                    .addFlashAttribute("exito", "El tipo de habitación se ha eliminado correctamente.");
        }

        return "redirect:/administracion/tipos-habitacion";
    }

    @GetMapping("/administracion/tipos/editar/{idHotel}")
    public String editarTipo(@PathVariable Integer idHotel, Model model) {
        Tipos_Habitacion tipoNuevo = tiposRepo.findById(idHotel).orElse(null);
        model.addAttribute("tipo", tipoNuevo);
        return "nuevo-tipo";
    }

    @GetMapping("/administracion/habitaciones/disponibles")
    public String consultarHabitacionesDisponibles(Model model) {
        // Obtenemos los resultados filtrados desde la base de datos
        model.addAttribute("listaDisponibles", habitacionesRepo.findHabitacionesDisponibles());
        return "consultas-disponibles"; // Nombre de la vista HTML
    }

    @GetMapping("/administracion/consultas/habitaciones-por-hotel")
    public String verHabitacionesPorHotelAndTipo(
            @RequestParam(required = false) Long hotelId,
            @RequestParam(required = false) String estado,
            Model model) {
        System.out.println(">>> HOTEL ID: " + hotelId + " | ESTADO: " + estado);

        var hoteles = hotelesRepo.findAll();
        model.addAttribute("hoteles",
                hoteles != null ? hoteles.stream().filter(h -> h.getActivo()).toList() : Collections.emptyList());

        var habitaciones = habitacionesRepo.findAll();
        if (habitaciones == null) {
            habitaciones = Collections.emptyList();
        }

        // 1. Filtro por Hotel
        if (hotelId != null) {
            habitaciones = habitaciones.stream()
                    .filter(h -> {
                        if (h.getHotel() == null || h.getHotel().getId() == null)
                            return false;
                        String idHotelHabitacion = String.valueOf(h.getHotel().getId());
                        String idHotelSeleccionado = String.valueOf(hotelId);
                        return idHotelHabitacion.equals(idHotelSeleccionado);
                    })
                    .toList();
        }

        // 2. Filtro por Estado (Aplica de forma simultánea a la lista resultante)
        if (estado != null && !estado.isEmpty()) {
            habitaciones = habitaciones.stream()
                    .filter(h -> h.getEstado() != null && h.getEstado().equalsIgnoreCase(estado))
                    .toList();
        }

        System.out.println(">>> TOTAL HABITACIONES TRAS FILTROS: " + habitaciones.size());

        model.addAttribute("habitaciones", habitaciones);
        return "consultas-habitaciones-hotel";
    }

    @GetMapping("/administracion/consultas/precio-rango")
    public String consultarPorRangoPrecio(
            @RequestParam(value = "precioMin", required = false) Double precioMin,
            @RequestParam(value = "precioMax", required = false) Double precioMax,
            Model model) {

        if (precioMin != null && precioMax != null) {
            // Validar que el precio mínimo no sea mayor que el máximo
            if (precioMin > precioMax) {
                model.addAttribute("error", "El precio mínimo no puede ser mayor que el precio máximo.");
                model.addAttribute("busquedaRealizada", false);
                model.addAttribute("precioMin", precioMin);
                model.addAttribute("precioMax", precioMax);
                return "consultas-precio-rango"; // Nombre de tu plantilla Thymeleaf
            }

            List<Habitaciones> habitaciones = habitacionesRepo.findByPrecioRango(precioMin, precioMax);
            model.addAttribute("listaHabitaciones", habitaciones);
            model.addAttribute("busquedaRealizada", true);
        }

        model.addAttribute("precioMin", precioMin);
        model.addAttribute("precioMax", precioMax);
        return "consultas-precio-rango";
    }

    @GetMapping("/administracion/consultas/hoteles-conteo")
    public String consultarHotelesConteo(Model model) {
        model.addAttribute("listaConteo", hotelesRepo.findHotelesConConteoHabitaciones());
        return "consultas-hoteles-conteo";
    }

    @GetMapping("/administracion/consultas/mantenimiento")
    public String consultarMantenimiento(Model model) {
        model.addAttribute("listaMantenimiento", habitacionesRepo.findByEstado("Mantenimiento"));
        return "consultas-mantenimiento";
    }

    @GetMapping("/administracion/consultas/habitaciones-disponibles-piso")
    public String verHabitacionesDisponiblesPorPiso(
            @RequestParam(required = false) Long hotelId,
            @RequestParam(required = false) Integer piso,
            Model model) {
        System.out.println(">>> CONSULTA PISO - HOTEL ID: " + hotelId + " | PISO: " + piso);

        // 1. Obtener hoteles activos para el dropdown
        var hoteles = hotelesRepo.findAll();
        model.addAttribute("hoteles",
                hoteles != null ? hoteles.stream().filter(h -> h.getActivo()).toList() : Collections.emptyList());

        var habitaciones = habitacionesRepo.findAll();
        if (habitaciones == null) {
            habitaciones = Collections.emptyList();
        }

        // 2. Filtrar SIEMPRE por estado "Disponible"
        habitaciones = habitaciones.stream()
                .filter(h -> h.getEstado() != null && h.getEstado().equalsIgnoreCase("Disponible"))
                .toList();

        // 3. Filtrar por Hotel si fue seleccionado
        if (hotelId != null) {
            habitaciones = habitaciones.stream()
                    .filter(h -> {
                        if (h.getHotel() == null || h.getHotel().getId() == null)
                            return false;
                        return String.valueOf(h.getHotel().getId()).equals(String.valueOf(hotelId));
                    })
                    .toList();
        }

        // 4. Filtrar por Piso si fue seleccionado
        if (piso != null) {
            habitaciones = habitaciones.stream()
                    .filter(h -> h.getPiso() != null && h.getPiso().equals(piso))
                    .toList();
        }

        model.addAttribute("habitaciones", habitaciones);
        return "consultas-habitaciones-piso";
    }

    @GetMapping("/administracion/asistente/chat")
    public String mostrarVistaChat(@RequestParam(required = false) String chatId,
            Authentication auth,
            Model model) {
        String email = auth.getName();
        Usuario usuario = usuarioRepository.findByEmail(email).orElseThrow();

        if (chatId == null || chatId.isEmpty()) {
            chatId = UUID.randomUUID().toString();
        } else {
            boolean esSuyo = conversacionUsuarioRepository.existsByConversationIdAndUsuarioEmail(chatId, email);
            if (!esSuyo) {
                return "redirect:/administracion/asistente/chat";
            }
        }

        List<ConversacionUsuario> misConversaciones = conversacionUsuarioRepository
                .findByUsuarioEmailOrderByFechaCreacionDesc(email);

        model.addAttribute("chatIdActual", chatId);
        model.addAttribute("conversaciones", misConversaciones);

        return "asistente";
    }

    // =========================================================================
    // CRUD DE ADMINISTRADORES / RECEPCIONISTAS (EXCLUSIVO PERFIL RECEPCIONISTA)
    // =========================================================================

    @GetMapping("/administracion/administradores")
    public String listarAdministradores(Model model) {
        List<com.proyecto_ing_software.proyecto.models.Usuario> listaAdmins = usuarioRepository
                .findByRolNombre("ROLE_RECEPCIONISTA");
        model.addAttribute("listaAdministradores", listaAdmins);
        return "administradores";
    }

    @GetMapping("/administracion/administradores/nuevo")
    public String nuevoAdministrador(Model model) {
        com.proyecto_ing_software.proyecto.models.Usuario admin = new com.proyecto_ing_software.proyecto.models.Usuario();
        admin.setActivo(true);
        model.addAttribute("adminUser", admin);
        return "nuevo-administrador";
    }

    @GetMapping("/administracion/administradores/editar/{id}")
    public String editarAdministrador(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        com.proyecto_ing_software.proyecto.models.Usuario admin = usuarioRepository.findById(id).orElse(null);
        if (admin == null) {
            redirectAttributes.addFlashAttribute("error", "El administrador solicitado no existe.");
            return "redirect:/administracion/administradores";
        }
        model.addAttribute("adminUser", admin);
        return "nuevo-administrador";
    }

    @PostMapping("/administracion/administradores/guardar")
    public String guardarAdministrador(
            @ModelAttribute("adminUser") com.proyecto_ing_software.proyecto.models.Usuario formAdmin,
            @RequestParam(value = "rawPassword", required = false) String rawPassword,
            RedirectAttributes redirectAttributes,
            Model model) {

        boolean esNuevo = (formAdmin.getIdUsuario() == null);

        // 1. Validar duplicidad de correo electrónico
        if (esNuevo) {
            if (usuarioRepository.existsByEmail(formAdmin.getEmail())) {
                model.addAttribute("error", "Error: Ya existe una cuenta registrada con este correo electrónico.");
                model.addAttribute("adminUser", formAdmin);
                return "nuevo-administrador";
            }
            if (rawPassword == null || rawPassword.trim().length() < 6) {
                model.addAttribute("error", "Error: La contraseña debe tener al menos 6 caracteres.");
                model.addAttribute("adminUser", formAdmin);
                return "nuevo-administrador";
            }
        } else {
            if (usuarioRepository.existsByEmailAndIdUsuarioNot(formAdmin.getEmail(), formAdmin.getIdUsuario())) {
                model.addAttribute("error", "Error: El correo electrónico ingresado ya pertenece a otro usuario.");
                model.addAttribute("adminUser", formAdmin);
                return "nuevo-administrador";
            }
        }

        com.proyecto_ing_software.proyecto.models.Rol rolAdmin = rolRepository.findByNombre("ROLE_RECEPCIONISTA")
                .orElseThrow(() -> new RuntimeException("Error: No existe ROLE_RECEPCIONISTA en la base de datos."));

        if (esNuevo) {
            com.proyecto_ing_software.proyecto.models.Usuario nuevo = new com.proyecto_ing_software.proyecto.models.Usuario();
            nuevo.setNombre(formAdmin.getNombre());
            nuevo.setEmail(formAdmin.getEmail());
            nuevo.setPassword(passwordEncoder.encode(rawPassword.trim()));
            nuevo.setActivo(formAdmin.getActivo() != null ? formAdmin.getActivo() : true);
            nuevo.setRol(rolAdmin);
            usuarioRepository.save(nuevo);
            redirectAttributes.addFlashAttribute("exito", "Administrador registrado exitosamente.");
        } else {
            com.proyecto_ing_software.proyecto.models.Usuario existente = usuarioRepository
                    .findById(formAdmin.getIdUsuario()).orElseThrow();
            existente.setNombre(formAdmin.getNombre());
            existente.setEmail(formAdmin.getEmail());
            existente.setActivo(formAdmin.getActivo() != null ? formAdmin.getActivo() : true);
            existente.setRol(rolAdmin);

            // Si escribieron una nueva contraseña en la edición, la ciframos y actualizamos
            if (rawPassword != null && !rawPassword.trim().isEmpty()) {
                if (rawPassword.trim().length() < 6) {
                    model.addAttribute("error", "Error: La nueva contraseña debe tener al menos 6 caracteres.");
                    model.addAttribute("adminUser", formAdmin);
                    return "nuevo-administrador";
                }
                existente.setPassword(passwordEncoder.encode(rawPassword.trim()));
            }
            usuarioRepository.save(existente);
            redirectAttributes.addFlashAttribute("exito", "Datos del administrador actualizados correctamente.");
        }

        return "redirect:/administracion/administradores";
    }

    @GetMapping("/administracion/administradores/eliminar/{id}")
    public String eliminarAdministrador(
            @PathVariable Long id,
            org.springframework.security.core.Authentication authentication,
            RedirectAttributes redirectAttributes) {

        com.proyecto_ing_software.proyecto.models.Usuario target = usuarioRepository.findById(id).orElse(null);
        if (target == null) {
            redirectAttributes.addFlashAttribute("error", "El administrador no fue encontrado.");
            return "redirect:/administracion/administradores";
        }

        // Evitar que el administrador en sesión borre su propia cuenta activa
        if (authentication != null && target.getEmail().equalsIgnoreCase(authentication.getName())) {
            redirectAttributes.addFlashAttribute("error",
                    "Por seguridad, no puedes eliminar tu propia cuenta en sesión.");
            return "redirect:/administracion/administradores";
        }

        usuarioRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("exito", "Cuenta de administrador eliminada correctamente.");
        return "redirect:/administracion/administradores";
    }

    // =========================================================================
    // CRUD DE CLIENTES / HUÉSPEDES (EXCLUSIVO PERFIL RECEPCIONISTA)
    // =========================================================================

    @GetMapping("/administracion/clientes")
    public String listarClientes(Model model) {
        List<com.proyecto_ing_software.proyecto.models.Usuario> listaClientes = usuarioRepository
                .findByRolNombre("ROLE_HUESPED");
        model.addAttribute("listaClientes", listaClientes);
        return "clientes";
    }

    @GetMapping("/administracion/clientes/nuevo")
    public String nuevoCliente(Model model) {
        com.proyecto_ing_software.proyecto.models.Usuario cliente = new com.proyecto_ing_software.proyecto.models.Usuario();
        cliente.setActivo(true);
        model.addAttribute("clienteUser", cliente);
        return "nuevo-cliente";
    }

    @GetMapping("/administracion/clientes/editar/{id}")
    public String editarCliente(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        com.proyecto_ing_software.proyecto.models.Usuario cliente = usuarioRepository.findById(id).orElse(null);
        if (cliente == null) {
            redirectAttributes.addFlashAttribute("error", "El cliente solicitado no existe.");
            return "redirect:/administracion/clientes";
        }
        model.addAttribute("clienteUser", cliente);
        return "nuevo-cliente";
    }

    @PostMapping("/administracion/clientes/guardar")
    public String guardarCliente(
            @ModelAttribute("clienteUser") com.proyecto_ing_software.proyecto.models.Usuario formCliente,
            @RequestParam(value = "rawPassword", required = false) String rawPassword,
            RedirectAttributes redirectAttributes,
            Model model) {

        boolean esNuevo = (formCliente.getIdUsuario() == null);

        if (esNuevo) {
            if (usuarioRepository.existsByEmail(formCliente.getEmail())) {
                model.addAttribute("error", "Error: Ya existe un cliente registrado con este correo electrónico.");
                model.addAttribute("clienteUser", formCliente);
                return "nuevo-cliente";
            }
            if (rawPassword == null || rawPassword.trim().length() < 6) {
                model.addAttribute("error", "Error: La contraseña debe tener al menos 6 caracteres.");
                model.addAttribute("clienteUser", formCliente);
                return "nuevo-cliente";
            }
        } else {
            if (usuarioRepository.existsByEmailAndIdUsuarioNot(formCliente.getEmail(), formCliente.getIdUsuario())) {
                model.addAttribute("error", "Error: El correo electrónico ingresado ya pertenece a otro usuario.");
                model.addAttribute("clienteUser", formCliente);
                return "nuevo-cliente";
            }
        }

        com.proyecto_ing_software.proyecto.models.Rol rolHuesped = rolRepository.findByNombre("ROLE_HUESPED")
                .orElseThrow(() -> new RuntimeException("Error: No existe el rol ROLE_HUESPED en la base de datos."));

        if (esNuevo) {
            com.proyecto_ing_software.proyecto.models.Usuario nuevo = new com.proyecto_ing_software.proyecto.models.Usuario();
            nuevo.setNombre(formCliente.getNombre());
            nuevo.setEmail(formCliente.getEmail());
            nuevo.setPassword(passwordEncoder.encode(rawPassword.trim()));
            nuevo.setActivo(formCliente.getActivo() != null ? formCliente.getActivo() : true);
            nuevo.setRol(rolHuesped);
            usuarioRepository.save(nuevo);
            redirectAttributes.addFlashAttribute("exito", "Cliente registrado exitosamente.");
        } else {
            com.proyecto_ing_software.proyecto.models.Usuario existente = usuarioRepository
                    .findById(formCliente.getIdUsuario()).orElseThrow();
            existente.setNombre(formCliente.getNombre());
            existente.setEmail(formCliente.getEmail());
            existente.setActivo(formCliente.getActivo() != null ? formCliente.getActivo() : true);
            existente.setRol(rolHuesped);

            if (rawPassword != null && !rawPassword.trim().isEmpty()) {
                if (rawPassword.trim().length() < 6) {
                    model.addAttribute("error", "Error: La nueva contraseña debe tener al menos 6 caracteres.");
                    model.addAttribute("clienteUser", formCliente);
                    return "nuevo-cliente";
                }
                existente.setPassword(passwordEncoder.encode(rawPassword.trim()));
            }
            usuarioRepository.save(existente);
            redirectAttributes.addFlashAttribute("exito", "Datos del cliente actualizados correctamente.");
        }

        return "redirect:/administracion/clientes";
    }

    @GetMapping("/administracion/clientes/eliminar/{id}")
    public String eliminarCliente(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        com.proyecto_ing_software.proyecto.models.Usuario target = usuarioRepository.findById(id).orElse(null);
        if (target == null) {
            redirectAttributes.addFlashAttribute("error", "El cliente no fue encontrado.");
            return "redirect:/administracion/clientes";
        }

        usuarioRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("exito", "Cuenta de cliente eliminada correctamente.");
        return "redirect:/administracion/clientes";
    }
}
