package com.proyecto_ing_software.proyecto.Controllador;

import java.time.LocalDateTime;
import java.util.ArrayList;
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
import org.springframework.web.bind.annotation.RequestMapping;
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
@RequestMapping("/cliente")
public class ClienteController {

    @Autowired
    private ReservacionRepository reservacionRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ConversacionUsuarioRepository conversacionUsuarioRepository;

    @Autowired
    private HotelesRepository hotelesRepo;

    @Autowired
    private TiposHabitacionRepository tiposRepo;

    @Autowired
    private HabitacionesRepository habitacionesRepo;

    @Autowired
    private PagosRepo pagoRepo;

    @Autowired
    private EmailService emailService;

    @Autowired
    private CotizadorService cotizadorService;

    @GetMapping("/index")
    public String indexCliente(Model model, Authentication authentication) {
        List<Hoteles> hotelesActivos = hotelesRepo.findByActivo(true);
        List<Habitaciones> disponibles = habitacionesRepo.findHabitacionesDisponibles();

        model.addAttribute("hoteles", hotelesActivos != null ? hotelesActivos : new ArrayList<>());
        model.addAttribute("habitacionesDisponibles", disponibles != null ? disponibles : new ArrayList<>());
        return "index-cliente";
    }

    @GetMapping("/reservaciones")
    public String misReservacionesCliente(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size,
            @RequestParam(required = false) String q,
            Model model,
            Authentication authentication) {
        String email = authentication.getName();
        String filtro = (q != null) ? q.trim() : "";
        Page<Reservacion> pagina = reservacionRepository.buscarPaginadasPorCliente(email, filtro,
                PageRequest.of(page, size));

        model.addAttribute("reservaciones", pagina.getContent());
        model.addAttribute("pagina", pagina);
        model.addAttribute("q", filtro);
        return "reservaciones-cliente";
    }

    @GetMapping("/reservacion/nueva")
    public String nuevaReservacionCliente(
            @RequestParam(required = false) Integer idHabitacion,
            Model model,
            Authentication authentication) {

        String email = authentication.getName();
        Usuario usuario = usuarioRepository.findByEmail(email).orElse(null);

        ReservacionFormDTO form = new ReservacionFormDTO();
        if (usuario != null) {
            form.setNombreHuesped(usuario.getNombre());
            form.setCorreoHuesped(usuario.getEmail());
        }
        form.setAdultos(1);
        form.setNinos(0);

        // Si el cliente seleccionó una habitación disponible desde las tarjetas del
        // hotel, precargamos todo:
        if (idHabitacion != null) {
            Habitaciones habSeleccionada = habitacionesRepo.findById(idHabitacion).orElse(null);
            if (habSeleccionada != null) {
                form.setHabitacion(habSeleccionada.getId_habitacion());
                if (habSeleccionada.getHotel() != null) {
                    form.setIdHotel(habSeleccionada.getHotel().getId());
                }
                if (habSeleccionada.getTipoHabitacion() != null) {
                    form.setIdTipoHabitacion(habSeleccionada.getTipoHabitacion().getId_tipo());
                    form.setTarifaNoche(habSeleccionada.getTipoHabitacion().getPrecioBase());
                    form.setTotal(habSeleccionada.getTipoHabitacion().getPrecioBase());
                    form.setPendiente(habSeleccionada.getTipoHabitacion().getPrecioBase());
                }
            }
        }

        model.addAttribute("reservationForm", form);
        model.addAttribute("hoteles", hotelesRepo.findByActivo(true));
        List<Tipos_Habitacion> tipos = tiposRepo.findAll();
        model.addAttribute("listaTipos", tipos != null ? tipos : new ArrayList<>());
        model.addAttribute("modoEdicion", false);

        return "reservacion-cliente";
    }

    @GetMapping("/reservacion/editar/{folio}")
    public String editarReservacionCliente(@PathVariable String folio, Model model, Authentication authentication,
            RedirectAttributes redirectAttributes) {
        String email = authentication.getName();
        Reservacion reservacion = reservacionRepository.findByFolio(folio);

        if (reservacion == null) {
            redirectAttributes.addFlashAttribute("error", "No se encontró la reservación solicitada.");
            return "redirect:/cliente/index";
        }

        // Mapear los datos de la reservación al DTO
        ReservacionFormDTO form = new ReservacionFormDTO();
        form.setFolio(reservacion.getFolio());
        form.setNombreHuesped(reservacion.getNombreHuesped());
        form.setTelefonoHuesped(reservacion.getTelefonoHuesped());
        form.setCorreoHuesped(reservacion.getCorreoHuesped());
        form.setFechaLlegada(reservacion.getFechaLlegada());
        form.setFechaSalida(reservacion.getFechaSalida());
        form.setNoches(reservacion.getNoches());
        form.setAdultos(reservacion.getAdultos());
        form.setNinos(reservacion.getNinos());

        if (reservacion.getHotel() != null) {
            form.setIdHotel(reservacion.getHotel().getId());
        }
        if (reservacion.getHabitacion() != null) {
            form.setHabitacion(reservacion.getHabitacion().getId_habitacion());
            if (reservacion.getHabitacion().getTipoHabitacion() != null) {
                form.setIdTipoHabitacion(reservacion.getHabitacion().getTipoHabitacion().getId_tipo());
            }
        }

        form.setNotasPeticiones(reservacion.getNotasPeticiones());
        form.setTarifaNoche(reservacion.getTarifaNoche());
        form.setTotal(reservacion.getTotal());
        form.setPendiente(reservacion.getPendiente());
        form.setEstatusPago(reservacion.getEstatusPago());

        model.addAttribute("reservationForm", form);
        model.addAttribute("hoteles", hotelesRepo.findByActivo(true));
        List<Tipos_Habitacion> tipos = tiposRepo.findAll();
        model.addAttribute("listaTipos", tipos != null ? tipos : new ArrayList<>());
        model.addAttribute("modoEdicion", true);

        return "reservacion-cliente";
    }

    @PostMapping("/reservacion/guardar")
    public String guardarReservacionCliente(@ModelAttribute("reservationForm") ReservacionFormDTO form,
            Authentication authentication, RedirectAttributes redirectAttributes) {
        String email = authentication.getName();
        Usuario usuario = usuarioRepository.findByEmail(email).orElse(null);

        Reservacion reservacion = reservacionRepository.findByFolio(form.getFolio());
        Habitaciones habitacionAntigua = null;

        if (reservacion == null) {
            reservacion = new Reservacion();
            reservacion.setFolio(form.getFolio());
            reservacion.setFechaCreacion(LocalDateTime.now());
        } else {
            habitacionAntigua = reservacion.getHabitacion();
        }

        if (usuario != null) {
            reservacion.setUsuario(usuario);
            if (form.getNombreHuesped() == null || form.getNombreHuesped().isBlank()) {
                reservacion.setNombreHuesped(usuario.getNombre());
            } else {
                reservacion.setNombreHuesped(form.getNombreHuesped());
            }
            reservacion.setCorreoHuesped(usuario.getEmail());
        } else {
            reservacion.setNombreHuesped(form.getNombreHuesped());
            reservacion.setCorreoHuesped(form.getCorreoHuesped());
        }

        reservacion.setTelefonoHuesped(form.getTelefonoHuesped());
        reservacion.setFechaLlegada(form.getFechaLlegada());
        reservacion.setFechaSalida(form.getFechaSalida());
        reservacion.setNoches(form.getNoches());
        reservacion.setAdultos(form.getAdultos());
        reservacion.setNinos(form.getNinos());
        reservacion.setNotasPeticiones(form.getNotasPeticiones());

        reservacion.setTarifaNoche(form.getTarifaNoche());

        reservacion.setEstatusPago(form.getEstatusPago() != null ? form.getEstatusPago() : "Pendiente");

        if (form.getIdHotel() != null) {
            Hoteles hotel = hotelesRepo.findById(form.getIdHotel()).orElse(null);
            reservacion.setHotel(hotel);
        }

        Habitaciones habitacionNueva = null;
        if (form.getHabitacion() != null) {
            habitacionNueva = habitacionesRepo.findById(form.getHabitacion()).orElse(null);
            reservacion.setHabitacion(habitacionNueva);
        }

        if (reservacion.getHabitacion() != null && reservacion.getHabitacion().getTipoHabitacion() != null) {
            double totalDinamico = cotizadorService.calcularTotalEstancia(
                    reservacion.getFechaLlegada(),
                    reservacion.getFechaSalida(),
                    reservacion.getHabitacion().getTipoHabitacion().getId_tipo(),
                    reservacion.getHabitacion().getTipoHabitacion().getPrecioBase());
            reservacion.setTotal(totalDinamico);
            reservacion.setPendiente(totalDinamico);
        }
        reservacionRepository.save(reservacion);
        emailService.enviarCorreoConfirmacion(reservacion.getCorreoHuesped(), reservacion);

        if (form.getMetodoPago() != null && !form.getMetodoPago().isEmpty() && form.getMonto() != null
                && form.getMonto() > 0) {
            String metodo = form.getMetodoPago().toLowerCase();
            Pago pago = null;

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
                pago.setReservacion(reservacion);
                pagoRepo.save(pago);
            }
        }

        redirectAttributes.addFlashAttribute("exito",
                "Tu reservación (" + reservacion.getFolio() + ") se ha guardado exitosamente.");
        return "redirect:/cliente/index";
    }

    @GetMapping("/reservacion/eliminar/{folio}")
    public String eliminarReservacionCliente(@PathVariable String folio, RedirectAttributes redirectAttributes) {
        Reservacion reservacion = reservacionRepository.findByFolio(folio);
        if (reservacion != null) {
            reservacionRepository.delete(reservacion);
            redirectAttributes.addFlashAttribute("exito", "Reservación " + folio + " cancelada correctamente.");
        }
        return "redirect:/cliente/reservaciones";
    }

    @GetMapping("/asistente/chat")
    public String cargarVistaChat(@RequestParam(required = false) String chatId,
            Authentication auth,
            Model model) {
        String email = auth.getName();
        Usuario usuario = usuarioRepository.findByEmail(email).orElseThrow();

        if (chatId == null || chatId.isEmpty()) {
            chatId = UUID.randomUUID().toString();
        } else {
            boolean esSuyo = conversacionUsuarioRepository.existsByConversationIdAndUsuarioEmail(chatId, email);
            if (!esSuyo) {
                return "redirect:/cliente/asistente/chat";
            }
        }

        List<ConversacionUsuario> misConversaciones = conversacionUsuarioRepository
                .findByUsuarioEmailOrderByFechaCreacionDesc(email);

        model.addAttribute("chatIdActual", chatId);
        model.addAttribute("conversaciones", misConversaciones);
        model.addAttribute("urlRegreso", "/cliente/index");

        return "asistente";
    }
}