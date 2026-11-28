package com.proyecto_ing_software.proyecto.Controllador;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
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
import com.proyecto_ing_software.proyecto.models.PagoEfectivo;
import com.proyecto_ing_software.proyecto.models.Reservacion;
import com.proyecto_ing_software.proyecto.models.Rol;
import com.proyecto_ing_software.proyecto.models.Tipos_Habitacion;
import com.proyecto_ing_software.proyecto.models.Usuario;
import com.proyecto_ing_software.proyecto.repository.ConversacionUsuarioRepository;
import com.proyecto_ing_software.proyecto.repository.HabitacionesRepository;
import com.proyecto_ing_software.proyecto.repository.HotelesRepository;
import com.proyecto_ing_software.proyecto.repository.PagosRepo;
import com.proyecto_ing_software.proyecto.repository.ReservacionRepository;
import com.proyecto_ing_software.proyecto.repository.RolRepository;
import com.proyecto_ing_software.proyecto.repository.TiposHabitacionRepository;
import com.proyecto_ing_software.proyecto.repository.UsuarioRepository;
import com.proyecto_ing_software.proyecto.services.CotizadorService;
import com.proyecto_ing_software.proyecto.services.EmailService;

@Controller
public class ControllerRecep {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private RolRepository rolRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ReservacionRepository reservacionRepo;

    @Autowired
    private HabitacionesRepository habitacionesRepo;

    @Autowired
    private HotelesRepository hotelesRepo;

    @Autowired
    private TiposHabitacionRepository tiposRepo;

    @Autowired
    private PagosRepo pagoRepo;

    @Autowired
    private ConversacionUsuarioRepository conversacionUsuarioRepository;

    @Autowired
    private EmailService emailService;

    @Autowired
    private CotizadorService cotizadorService;

    private void cargarUsuarioEnModelo(Authentication auth, Model model) {
        if (auth != null && auth.isAuthenticated()) {
            usuarioRepository.findByEmail(auth.getName())
                    .ifPresent(u -> model.addAttribute("usuario", u));
        }
    }

    // =========================================================================
    // 1. GESTIÓN DE RECEPCIONISTAS (DESDE EL PANEL DE ADMINISTRACIÓN)
    // =========================================================================

    @GetMapping("/administracion/recepcionistas")
    public String listarRecepcionistas(Model model, Authentication auth) {
        cargarUsuarioEnModelo(auth, model);
        List<Usuario> listaRecepcionistas = usuarioRepository.findByRolNombre("ROLE_ADMINISTRADOR");
        model.addAttribute("listaRecepcionistas", listaRecepcionistas);
        return "recepcionistas";
    }

    @GetMapping("/administracion/recepcionistas/nuevo")
    public String nuevoRecepcionista(Model model, Authentication auth) {
        cargarUsuarioEnModelo(auth, model);
        Usuario recep = new Usuario();
        recep.setActivo(true);
        model.addAttribute("recepUser", recep);
        return "nuevo-recepcionista";
    }

    @GetMapping("/administracion/recepcionistas/editar/{id}")
    public String editarRecepcionista(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes,
            Authentication auth) {
        cargarUsuarioEnModelo(auth, model);
        Usuario recep = usuarioRepository.findById(id).orElse(null);
        if (recep == null) {
            redirectAttributes.addFlashAttribute("error", "El recepcionista solicitado no existe.");
            return "redirect:/administracion/recepcionistas";
        }
        model.addAttribute("recepUser", recep);
        return "nuevo-recepcionista";
    }

    @PostMapping("/administracion/recepcionistas/guardar")
    public String guardarRecepcionista(
            @ModelAttribute("recepUser") Usuario formRecep,
            @RequestParam(value = "rawPassword", required = false) String rawPassword,
            RedirectAttributes redirectAttributes,
            Model model) {

        boolean esNuevo = (formRecep.getIdUsuario() == null);

        if (esNuevo) {
            if (usuarioRepository.existsByEmail(formRecep.getEmail())) {
                model.addAttribute("error", "Error: Ya existe una cuenta registrada con este correo electrónico.");
                model.addAttribute("recepUser", formRecep);
                return "nuevo-recepcionista";
            }
            if (rawPassword == null || rawPassword.trim().length() < 6) {
                model.addAttribute("error", "Error: La contraseña debe tener al menos 6 caracteres.");
                model.addAttribute("recepUser", formRecep);
                return "nuevo-recepcionista";
            }
        } else {
            if (usuarioRepository.existsByEmailAndIdUsuarioNot(formRecep.getEmail(), formRecep.getIdUsuario())) {
                model.addAttribute("error", "Error: El correo electrónico ingresado ya pertenece a otro usuario.");
                model.addAttribute("recepUser", formRecep);
                return "nuevo-recepcionista";
            }
        }

        Rol rolRecep = rolRepository.findByNombre("ROLE_ADMINISTRADOR")
                .orElseThrow(() -> new RuntimeException("Error: No existe ROLE_ADMINISTRADOR en la base de datos."));

        if (esNuevo) {
            Usuario nuevo = new Usuario();
            nuevo.setNombre(formRecep.getNombre());
            nuevo.setEmail(formRecep.getEmail());
            nuevo.setPassword(passwordEncoder.encode(rawPassword.trim()));
            nuevo.setActivo(formRecep.getActivo() != null ? formRecep.getActivo() : true);
            nuevo.setRol(rolRecep);
            usuarioRepository.save(nuevo);
            redirectAttributes.addFlashAttribute("exito", "Recepcionista registrado exitosamente.");
        } else {
            Usuario existente = usuarioRepository.findById(formRecep.getIdUsuario()).orElseThrow();
            existente.setNombre(formRecep.getNombre());
            existente.setEmail(formRecep.getEmail());
            existente.setActivo(formRecep.getActivo() != null ? formRecep.getActivo() : true);
            existente.setRol(rolRecep);

            if (rawPassword != null && !rawPassword.trim().isEmpty()) {
                if (rawPassword.trim().length() < 6) {
                    model.addAttribute("error", "Error: La nueva contraseña debe tener al menos 6 caracteres.");
                    model.addAttribute("recepUser", formRecep);
                    return "nuevo-recepcionista";
                }
                existente.setPassword(passwordEncoder.encode(rawPassword.trim()));
            }
            usuarioRepository.save(existente);
            redirectAttributes.addFlashAttribute("exito", "Datos del recepcionista actualizados correctamente.");
        }

        return "redirect:/administracion/recepcionistas";
    }

    @GetMapping("/administracion/recepcionistas/eliminar/{id}")
    public String eliminarRecepcionista(
            @PathVariable Long id,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        Usuario target = usuarioRepository.findById(id).orElse(null);
        if (target == null) {
            redirectAttributes.addFlashAttribute("error", "El recepcionista no fue encontrado.");
            return "redirect:/administracion/recepcionistas";
        }

        if (authentication != null && target.getEmail().equalsIgnoreCase(authentication.getName())) {
            redirectAttributes.addFlashAttribute("error",
                    "Por seguridad, no puedes eliminar tu propia cuenta en sesión.");
            return "redirect:/administracion/recepcionistas";
        }

        usuarioRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("exito", "Cuenta de recepcionista eliminada correctamente.");
        return "redirect:/administracion/recepcionistas";
    }

    // =========================================================================
    // 2. PORTAL OPERATIVO DE RECEPCIÓN (/recepcion/**) - ROLE_ADMINISTRADOR
    // =========================================================================

    @GetMapping("/recepcion")
    public String raizRecepcion() {
        return "redirect:/recepcion/index";
    }

    // VISTA 1: DASHBOARD DE MOSTRADOR (EL TURNO DE HOY)
    @GetMapping("/recepcion/index")
    public String dashboardMostrador(Model model, Authentication auth) {
        cargarUsuarioEnModelo(auth, model);
        LocalDate hoy = LocalDate.now();

        List<Reservacion> checkInsPendientes = reservacionRepo.findCheckInsPendientes(hoy);
        List<Reservacion> huespedesActivos = reservacionRepo.findHuespedesHospedados();

        long salidasHoyCount = huespedesActivos.stream()
                .filter(r -> r.getFechaSalida() != null && !r.getFechaSalida().isAfter(hoy))
                .count();

        Long disponiblesAhora = habitacionesRepo.countByEstado("Disponible");
        Long enLimpieza = habitacionesRepo.countByEstado("Limpieza");

        model.addAttribute("fechaHoy", hoy);
        model.addAttribute("checkInsPendientes", checkInsPendientes);
        model.addAttribute("huespedesActivos", huespedesActivos);
        model.addAttribute("kpiLlegadasHoy", checkInsPendientes.size());
        model.addAttribute("kpiHospedados", huespedesActivos.size());
        model.addAttribute("kpiSalidasHoy", salidasHoyCount);
        model.addAttribute("kpiDisponibles", disponiblesAhora != null ? disponiblesAhora : 0);
        model.addAttribute("kpiLimpieza", enLimpieza != null ? enLimpieza : 0);

        return "recepcion-index";
    }

    // ACCIÓN: EJECUTAR CHECK-IN EN MOSTRADOR
    @PostMapping("/recepcion/checkin/{folio}")
    public String realizarCheckIn(
            @PathVariable String folio,
            @RequestParam(value = "montoCobrado", required = false, defaultValue = "0") Double montoCobrado,
            RedirectAttributes redirectAttributes) {

        Reservacion res = reservacionRepo.findByFolio(folio);
        if (res == null) {
            redirectAttributes.addFlashAttribute("error", "No se encontró la reservación con folio " + folio);
            return "redirect:/recepcion/index";
        }

        // Si el recepcionista cobró saldo pendiente al entregar la llave
        if (montoCobrado != null && montoCobrado > 0) {
            double nuevoPendiente = Math.max(0.0, res.getPendiente() - montoCobrado);
            res.setPendiente(nuevoPendiente);
            res.setEstatusPago(nuevoPendiente <= 0.01 ? "Pagado" : "Parcial");

            PagoEfectivo pagoMostrador = new PagoEfectivo();
            pagoMostrador.setMonto(montoCobrado);
            pagoMostrador.setMontoRecibido(montoCobrado);
            pagoMostrador.setCambio(0.0);
            pagoMostrador.setReservacion(res);
            pagoRepo.save(pagoMostrador);
        }

        res.setEstatusEstancia("Hospedado");
        if (res.getHabitacion() != null) {
            Habitaciones hab = res.getHabitacion();
            hab.setEstado("Ocupada");
            habitacionesRepo.save(hab);
        }

        reservacionRepo.save(res);
        redirectAttributes.addFlashAttribute("exito",
                "Check-In registrado: " + res.getNombreHuesped() + " ingresó a la habitación " +
                        (res.getHabitacion() != null ? res.getHabitacion().getNumero() : ""));
        return "redirect:/recepcion/index";
    }

    // ACCIÓN: EJECUTAR CHECK-OUT Y ENVIAR CUARTO A LIMPIEZA
    @PostMapping("/recepcion/checkout/{folio}")
    public String realizarCheckOut(
            @PathVariable String folio,
            @RequestParam(value = "cargosExtraNuevos", required = false, defaultValue = "0") Double cargosExtraNuevos,
            @RequestParam(value = "liquidarSaldo", required = false, defaultValue = "true") boolean liquidarSaldo,
            RedirectAttributes redirectAttributes) {

        Reservacion res = reservacionRepo.findByFolio(folio);
        if (res == null) {
            redirectAttributes.addFlashAttribute("error", "No se encontró la reservación con folio " + folio);
            return "redirect:/recepcion/index";
        }

        if (cargosExtraNuevos != null && cargosExtraNuevos > 0) {
            double cargosActuales = res.getCargosExtra() != null ? res.getCargosExtra() : 0.0;
            res.setCargosExtra(cargosActuales + cargosExtraNuevos);
            res.setTotal(res.getTotal() + cargosExtraNuevos);
            res.setPendiente(res.getPendiente() + cargosExtraNuevos);
        }

        if (liquidarSaldo && res.getPendiente() > 0) {
            double montoLiquidado = res.getPendiente();
            res.setPendiente(0.0);
            res.setEstatusPago("Pagado");

            PagoEfectivo pagoSalida = new PagoEfectivo();
            pagoSalida.setMonto(montoLiquidado);
            pagoSalida.setMontoRecibido(montoLiquidado);
            pagoSalida.setCambio(0.0);
            pagoSalida.setReservacion(res);
            pagoRepo.save(pagoSalida);
        }

        res.setEstatusEstancia("Finalizada");
        if (res.getHabitacion() != null) {
            Habitaciones hab = res.getHabitacion();
            // Al salir el huésped, pasa a "Limpieza" hasta que el personal la libere
            hab.setEstado("Limpieza");
            habitacionesRepo.save(hab);
        }

        reservacionRepo.save(res);
        redirectAttributes.addFlashAttribute("exito",
                "Check-Out completado para el folio " + folio + ". La habitación pasó a estado de Limpieza.");
        return "redirect:/recepcion/index";
    }

    // VISTA 2: RACK INTERACTIVO DE HABITACIONES (MAPA VISUAL DE ESTADOS)
    @GetMapping("/recepcion/rack")
    public String rackHabitaciones(
            @RequestParam(value = "idHotel", required = false) Integer idHotel,
            @RequestParam(value = "estado", required = false) String estado,
            Model model,
            Authentication auth) {

        cargarUsuarioEnModelo(auth, model);
        List<Hoteles> hotelesActivos = hotelesRepo.findByActivo(true);
        List<Habitaciones> habitaciones = habitacionesRepo.findAllHabitacionesConDetalles().stream()
                .filter(h -> h.getHotel() != null && Boolean.TRUE.equals(h.getHotel().getActivo()))
                .toList();

        if (idHotel != null) {
            habitaciones = habitaciones.stream()
                    .filter(h -> h.getHotel().getId().equals(idHotel))
                    .toList();
        }
        if (estado != null && !estado.isBlank()) {
            habitaciones = habitaciones.stream()
                    .filter(h -> h.getEstado() != null && h.getEstado().equalsIgnoreCase(estado))
                    .toList();
        }

        model.addAttribute("hoteles", hotelesActivos);
        model.addAttribute("habitaciones", habitaciones);
        model.addAttribute("idHotelSel", idHotel);
        model.addAttribute("estadoSel", estado);
        return "recepcion-rack";
    }

    // ACCIÓN RÁPIDA EN RACK: CAMBIAR ESTADO FÍSICO DE HABITACIÓN (Limpieza ->
    // Disponible, etc.)
    @PostMapping("/recepcion/habitacion/estado")
    public String cambiarEstadoHabitacion(
            @RequestParam("idHabitacion") Integer idHabitacion,
            @RequestParam("nuevoEstado") String nuevoEstado,
            RedirectAttributes redirectAttributes) {

        Habitaciones hab = habitacionesRepo.findById(idHabitacion).orElse(null);
        if (hab != null) {
            hab.setEstado(nuevoEstado);
            habitacionesRepo.save(hab);
            redirectAttributes.addFlashAttribute("exito",
                    "Habitación " + hab.getNumero() + " actualizada a estado: " + nuevoEstado);
        }
        return "redirect:/recepcion/rack";
    }

    // VISTA 3: COTIZADOR DE DISPONIBILIDAD DESPUÉS DE FECHA X (RANGO DE FECHAS)
    @GetMapping("/recepcion/disponibilidad")
    public String disponibilidadPorFechas(
            @RequestParam(value = "idHotel", required = false) Integer idHotel,
            @RequestParam(value = "fechaLlegada", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaLlegada,
            @RequestParam(value = "fechaSalida", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaSalida,
            @RequestParam(value = "capacidad", required = false) Integer capacidad,
            Model model,
            Authentication auth) {

        cargarUsuarioEnModelo(auth, model);
        model.addAttribute("hoteles", hotelesRepo.findByActivo(true));

        if (fechaLlegada == null) {
            fechaLlegada = LocalDate.now();
        }
        if (fechaSalida == null) {
            fechaSalida = fechaLlegada.plusDays(1);
        }

        if (!fechaSalida.isAfter(fechaLlegada)) {
            model.addAttribute("error", "La fecha de salida debe ser posterior a la fecha de llegada.");
            model.addAttribute("habitacionesDisponibles", List.of());
        } else {
            List<Habitaciones> disponibles = habitacionesRepo.buscarDisponiblesPorFechas(
                    idHotel, fechaLlegada, fechaSalida, capacidad);
            long noches = java.time.temporal.ChronoUnit.DAYS.between(fechaLlegada, fechaSalida);
            model.addAttribute("habitacionesDisponibles", disponibles);
            model.addAttribute("nochesCalculadas", noches);
        }

        model.addAttribute("idHotelSel", idHotel);
        model.addAttribute("fechaLlegada", fechaLlegada);
        model.addAttribute("fechaSalida", fechaSalida);
        model.addAttribute("capacidadSel", capacidad);

        return "recepcion-disponibilidad";
    }

    @GetMapping("/recepcion/reservaciones")
    public String listarReservacionesRecepcion(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size,
            @RequestParam(required = false) String q,
            Model model,
            Authentication auth) {
        cargarUsuarioEnModelo(auth, model);
        String filtro = (q != null) ? q.trim() : "";
        Page<Reservacion> pagina = reservacionRepo.buscarPaginadas(filtro, PageRequest.of(page, size));

        model.addAttribute("reservations", pagina.getContent());
        model.addAttribute("pagina", pagina);
        model.addAttribute("q", filtro);
        return "recepcion-reservaciones";
    }

    @GetMapping("/recepcion/reservacion/nueva")
    public String nuevaReservacionMostrador(
            @RequestParam(value = "idHotel", required = false) Integer idHotel,
            @RequestParam(value = "idHabitacion", required = false) Integer idHabitacion,
            @RequestParam(value = "fechaLlegada", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaLlegada,
            @RequestParam(value = "fechaSalida", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaSalida,
            Model model,
            Authentication auth) {

        cargarUsuarioEnModelo(auth, model);
        ReservacionFormDTO form = new ReservacionFormDTO();
        form.setFolio("RES-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        form.setFechaLlegada(fechaLlegada != null ? fechaLlegada : LocalDate.now());
        form.setFechaSalida(fechaSalida != null ? fechaSalida : LocalDate.now().plusDays(1));

        long noches = Math.max(1,
                java.time.temporal.ChronoUnit.DAYS.between(form.getFechaLlegada(), form.getFechaSalida()));
        form.setNoches((int) noches);
        form.setAdultos(1);
        form.setNinos(0);

        if (idHotel != null) {
            form.setIdHotel(idHotel);
        }
        if (idHabitacion != null) {
            Habitaciones hab = habitacionesRepo.findById(idHabitacion).orElse(null);
            if (hab != null) {
                form.setHabitacion(hab.getId_habitacion());
                form.setIdHotel(hab.getHotel().getId());
                if (hab.getTipoHabitacion() != null) {
                    form.setIdTipoHabitacion(hab.getTipoHabitacion().getId_tipo());
                    double tarifa = hab.getTipoHabitacion().getPrecioBase();
                    form.setTarifaNoche(tarifa);
                    form.setTotal(tarifa * noches);
                    form.setPendiente(tarifa * noches);
                }
            }
        }

        model.addAttribute("reservationForm", form);
        model.addAttribute("hoteles", hotelesRepo.findByActivo(true));
        model.addAttribute("listaHabitaciones", habitacionesRepo.findAllActiveHotelsHabitaciones());
        List<Tipos_Habitacion> tipos = tiposRepo.findAll();
        model.addAttribute("listaTipos", tipos != null ? tipos : new ArrayList<>());

        return "recepcion-nueva-reservacion";
    }

    @PostMapping("/recepcion/reservacion/guardar")
    public String guardarReservacionMostrador(
            @ModelAttribute("reservationForm") ReservacionFormDTO form,
            @RequestParam(value = "hacerCheckInInmediato", required = false, defaultValue = "false") boolean hacerCheckInInmediato,
            RedirectAttributes redirectAttributes) {

        Reservacion reservacion = reservacionRepo.findByFolio(form.getFolio());
        if (reservacion == null) {
            reservacion = new Reservacion();
            reservacion.setFolio(form.getFolio());
            reservacion.setFechaCreacion(LocalDateTime.now());
        }

        reservacion.setNombreHuesped(form.getNombreHuesped());
        reservacion.setTelefonoHuesped(form.getTelefonoHuesped());
        reservacion.setCorreoHuesped(form.getCorreoHuesped());
        reservacion.setFechaLlegada(form.getFechaLlegada());
        reservacion.setFechaSalida(form.getFechaSalida());
        reservacion.setNoches(form.getNoches());
        reservacion.setAdultos(form.getAdultos() != null ? form.getAdultos() : 1);
        reservacion.setNinos(form.getNinos() != null ? form.getNinos() : 0);
        reservacion.setNotasPeticiones(form.getNotasPeticiones());
        reservacion.setEstatusPago(form.getEstatusPago() != null ? form.getEstatusPago() : "Pendiente");

        // 1. PRIMERO BUSCAMOS EL HOTEL Y LA HABITACIÓN EN LA BD
        if (form.getIdHotel() != null) {
            Hoteles hotel = hotelesRepo.findById(form.getIdHotel()).orElse(null);
            reservacion.setHotel(hotel);
        }

        Habitaciones habitacionNueva = null;
        if (form.getHabitacion() != null) {
            habitacionNueva = habitacionesRepo.findById(form.getHabitacion()).orElse(null);
            reservacion.setHabitacion(habitacionNueva);
        }

        // 2. AHORA SÍ, USAMOS 'habitacionNueva' PARA LA LÓGICA DINÁMICA DE COTIZACIÓN
        if (habitacionNueva != null && habitacionNueva.getTipoHabitacion() != null) {
            double precioBaseOficial = habitacionNueva.getTipoHabitacion().getPrecioBase();
            double totalDinamico = cotizadorService.calcularTotalEstancia(
                    reservacion.getFechaLlegada(),
                    reservacion.getFechaSalida(),
                    habitacionNueva.getTipoHabitacion().getId_tipo(),
                    precioBaseOficial);
            reservacion.setTarifaNoche(precioBaseOficial);
            reservacion.setTotal(totalDinamico);

            // Si el estatus es "Pagado en Mostrador", el saldo pendiente es 0, de lo
            // contrario es el total dinámico.
            if ("Pagado".equalsIgnoreCase(reservacion.getEstatusPago())) {
                reservacion.setPendiente(0.0);
            } else {
                reservacion.setPendiente(totalDinamico);
            }
        }

        // 3. FINALMENTE EVALUAMOS EL CHECK-IN INMEDIATO Y GUARDAMOS
        if (hacerCheckInInmediato) {
            reservacion.setEstatusEstancia("Hospedado");
            if (habitacionNueva != null) {
                habitacionNueva.setEstado("Ocupada");
                habitacionesRepo.save(habitacionNueva);
            }
        } else {
            reservacion.setEstatusEstancia("Confirmada");
        }

        reservacionRepo.save(reservacion);

        if (reservacion.getCorreoHuesped() != null && !reservacion.getCorreoHuesped().isBlank()) {
            try {
                emailService.enviarCorreoConfirmacion(reservacion.getCorreoHuesped(), reservacion);
            } catch (Exception ignored) {
            }
        }

        redirectAttributes.addFlashAttribute("exito",
                "Reservación " + reservacion.getFolio() + " registrada exitosamente.");
        return "redirect:/recepcion/index";
    }

    @PostMapping("/recepcion/reservacion/cancelar/{folio}")
    public String cancelarReservacion(@PathVariable String folio, RedirectAttributes redirectAttributes) {
        Reservacion res = reservacionRepo.findByFolio(folio);
        if (res != null) {
            res.setEstatusEstancia("Cancelada");
            if (res.getHabitacion() != null && "Ocupada".equalsIgnoreCase(res.getHabitacion().getEstado())) {
                res.getHabitacion().setEstado("Disponible");
                habitacionesRepo.save(res.getHabitacion());
            }
            reservacionRepo.save(res);
            redirectAttributes.addFlashAttribute("exito",
                    "La reservación " + folio + " fue cancelada y la habitación liberada.");
        }
        return "redirect:/recepcion/reservaciones";
    }

    // VISTA 5: ASISTENTE IA LUCHITO PARA RECEPCIONISTA
    @GetMapping("/recepcion/asistente/chat")
    public String mostrarVistaChatRecepcion(
            @RequestParam(required = false) String chatId,
            Authentication auth,
            Model model) {
        cargarUsuarioEnModelo(auth, model);
        String email = auth.getName();
        Usuario usuario = usuarioRepository.findByEmail(email).orElseThrow();

        if (chatId == null || chatId.isEmpty()) {
            chatId = UUID.randomUUID().toString();
        } else {
            boolean esSuyo = conversacionUsuarioRepository.existsByConversationIdAndUsuarioEmail(chatId, email);
            if (!esSuyo) {
                return "redirect:/recepcion/asistente/chat";
            }
        }

        List<ConversacionUsuario> misConversaciones = conversacionUsuarioRepository
                .findByUsuarioEmailOrderByFechaCreacionDesc(email);

        model.addAttribute("chatIdActual", chatId);
        model.addAttribute("conversaciones", misConversaciones);
        model.addAttribute("urlRegreso", "/recepcion/index");

        return "asistente";
    }
}