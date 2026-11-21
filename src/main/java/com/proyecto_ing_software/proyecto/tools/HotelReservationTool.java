package com.proyecto_ing_software.proyecto.tools;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.proyecto_ing_software.proyecto.dto.ActualizarReservacionRequest;
import com.proyecto_ing_software.proyecto.dto.CrearReservacionRequest;
import com.proyecto_ing_software.proyecto.dto.DisponibilidadFechasRequest;
import com.proyecto_ing_software.proyecto.dto.EliminarReservacionRequest;
import com.proyecto_ing_software.proyecto.models.Habitaciones;
import com.proyecto_ing_software.proyecto.models.Hoteles;
import com.proyecto_ing_software.proyecto.models.Reservacion;
import com.proyecto_ing_software.proyecto.models.Usuario;
import com.proyecto_ing_software.proyecto.repository.CuponDescuentoRepository;
import com.proyecto_ing_software.proyecto.repository.HabitacionesRepository;
import com.proyecto_ing_software.proyecto.repository.HotelesRepository;
import com.proyecto_ing_software.proyecto.repository.ReservacionRepository;
import com.proyecto_ing_software.proyecto.repository.TarifaTemporadaRepository;
import com.proyecto_ing_software.proyecto.repository.UsuarioRepository;
import com.proyecto_ing_software.proyecto.services.CotizadorService;
import com.proyecto_ing_software.proyecto.services.EmailService;

import jakarta.transaction.Transactional;

@Component
public class HotelReservationTool {

    private final ReservacionRepository reservacionRepository;
    private final HotelesRepository hotelesRepository;
    private final HabitacionesRepository habitacionesRepository;
    private final UsuarioRepository usuarioRepository;

    public HotelReservationTool(ReservacionRepository reservacionRepository,
            HotelesRepository hotelesRepository,
            HabitacionesRepository habitacionesRepository, UsuarioRepository usuarioRepository) {
        this.reservacionRepository = reservacionRepository;
        this.hotelesRepository = hotelesRepository;
        this.habitacionesRepository = habitacionesRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Autowired
    private EmailService emailService;

    @Autowired
    private CotizadorService cotizadorService;

    @Autowired
    private TarifaTemporadaRepository tarifaTemporadaRepository;

    @Autowired
    private CuponDescuentoRepository cuponDescuentoRepository;

    @Transactional
    @Tool(description = "Crea una nueva reservación de hotel en el sistema cuando el usuario proporciona todos los datos necesarios (nombre, teléfono, correo, hotel, habitación, fechas de llegada y salida, adultos y niños). Verifica disponibilidad por fechas, evita cruces y calcula costos automáticamente.")
    public String crearReservacion(CrearReservacionRequest request) {
        try {
            // 0. VALIDACIÓN ESTRICTA DE CAMPOS OBLIGATORIOS
            if (request.nombreHuesped() == null || request.nombreHuesped().isBlank() ||
                    request.telefonoHuesped() == null || request.telefonoHuesped().isBlank() ||
                    request.correoHuesped() == null || request.correoHuesped().isBlank() ||
                    request.nombreHotel() == null || request.nombreHotel().isBlank() ||
                    request.numeroHabitacion() == null || request.numeroHabitacion().isBlank() ||
                    request.fechaLlegada() == null || request.fechaLlegada().isBlank() ||
                    request.fechaSalida() == null || request.fechaSalida().isBlank() ||
                    request.adultos() == null) {

                return "Error: No se puede completar la reservación porque faltan datos obligatorios. " +
                        "Asegúrate de proporcionar: Nombre completo, teléfono, correo, hotel, número de habitación, fechas de llegada y salida, y número de adultos.";
            }

            // 1. Buscar hotel por nombre (flexible)
            Hoteles hotel = hotelesRepository.findAll().stream()
                    .filter(h -> h.getName().equalsIgnoreCase(request.nombreHotel()) ||
                            h.getName().toLowerCase().contains(request.nombreHotel().toLowerCase()))
                    .findFirst()
                    .orElse(null);

            if (hotel == null) {
                return "Error: No se encontró el hotel con el nombre '" + request.nombreHotel() + "'.";
            }

            // 2. Buscar habitación por número y hotel
            Habitaciones habitacion = habitacionesRepository.findAll().stream()
                    .filter(h -> h.getHotel().getId().equals(hotel.getId()) &&
                            h.getNumero().equalsIgnoreCase(request.numeroHabitacion()))
                    .findFirst()
                    .orElse(null);

            if (habitacion == null) {
                return "Error: No se encontró la habitación número '" + request.numeroHabitacion() + "' en el hotel "
                        + hotel.getName() + ".";
            }

            // Validar que no esté en Mantenimiento de forma permanente
            if ("Mantenimiento".equalsIgnoreCase(habitacion.getEstado())) {
                return "Error: La habitación " + request.numeroHabitacion()
                        + " se encuentra en Mantenimiento y no puede ser reservada.";
            }

            // 3. Calcular y validar fechas
            LocalDate llegada = LocalDate.parse(request.fechaLlegada());
            LocalDate salida = LocalDate.parse(request.fechaSalida());
            LocalDate hoy = LocalDate.now();

            // REGLA 1: La fecha de llegada no puede ser en el pasado
            if (llegada.isBefore(hoy)) {
                return "Error: La fecha de llegada (" + llegada + ") no puede ser anterior a la fecha actual (" + hoy
                        + ").";
            }

            // REGLA 2: La fecha de salida debe ser posterior a la de llegada
            if (!salida.isAfter(llegada)) {
                return "Error: La fecha de salida debe ser estrictamente posterior a la fecha de llegada.";
            }

            // VALIDACIÓN INTELIGENTE DE CRUCE DE FECHAS
            List<Reservacion> reservacionesActivas = reservacionRepository.findAll();
            // En crearReservacion (línea 115):
            boolean tieneCruceFechas = reservacionesActivas.stream()
                    .filter(res -> res.getEstatusEstancia() == null
                            || !res.getEstatusEstancia().equalsIgnoreCase("Cancelada"))
                    .filter(res -> res.getHabitacion() != null
                            && res.getHabitacion().getId_habitacion().equals(habitacion.getId_habitacion()))
                    .anyMatch(res -> llegada.isBefore(res.getFechaSalida()) && salida.isAfter(res.getFechaLlegada()));

            if (tieneCruceFechas) {
                return "Error: La habitación " + request.numeroHabitacion() +
                        " ya cuenta con una reservación activa que se cruza con las fechas seleccionadas (" + llegada
                        + " al " + salida + "). " +
                        "Recuerde que solo se puede reservar si la habitación está libre o si la estancia anterior concluye antes de su llegada.";
            }

            // 4. Calcular noches y costos
            int noches = (int) ChronoUnit.DAYS.between(llegada, salida);
            double tarifaNoche = habitacion.getTipoHabitacion().getPrecioBase();
            double total = cotizadorService.calcularTotalEstancia(llegada, salida,
                    habitacion.getTipoHabitacion().getId_tipo(), tarifaNoche);

            // Primero buscamos por el correo del huésped proporcionado
            Usuario usuario = null;
            if (request.correoHuesped() != null && !request.correoHuesped().isBlank()) {
                usuario = usuarioRepository.findByEmail(request.correoHuesped().trim()).orElse(null);
            }
            // Si no se encontró por correo y viene idUsuario, buscamos por ID
            if (usuario == null && request.idUsuario() != null) {
                usuario = usuarioRepository.findById(request.idUsuario().longValue()).orElse(null);
            }

            String correoFinal = (usuario != null && usuario.getEmail() != null)
                    ? usuario.getEmail()
                    : request.correoHuesped().trim();

            // Generar folio único
            String folio = "RES-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

            double totalSinCupon = total;
            // 4.5. VALIDACIÓN Y APLICACIÓN DE CUPÓN DE DESCUENTO (SI SE PROPORCIONÓ)
            com.proyecto_ing_software.proyecto.models.CuponDescuento cuponAplicado = null;
            String notaCupon = "";
            String textoConfirmacionCupon = "";

            if (request.codigoCupon() != null && !request.codigoCupon().isBlank()) {
                String codigoLimpio = request.codigoCupon().trim().toUpperCase();
                cuponAplicado = cuponDescuentoRepository.findByCodigoIgnoreCase(codigoLimpio).orElse(null);

                if (cuponAplicado == null) {
                    return "Error: El código de cupón '" + codigoLimpio
                            + "' no existe en el sistema. Verifica el código o continúa sin cupón.";
                }
                if (Boolean.TRUE.equals(cuponAplicado.getUsado())) {
                    return "Error: El cupón '" + codigoLimpio
                            + "' ya fue canjeado anteriormente y no puede reutilizarse.";
                }
                if (cuponAplicado.getFechaExpiracion() != null && cuponAplicado.getFechaExpiracion().isBefore(hoy)) {
                    return "Error: El cupón '" + codigoLimpio + "' ha expirado.";
                }
                if (cuponAplicado.getCorreoAsociado() != null && !cuponAplicado.getCorreoAsociado().isBlank()
                        && !cuponAplicado.getCorreoAsociado().equalsIgnoreCase(correoFinal)) {
                    return "Error: El cupón '" + codigoLimpio + "' es exclusivo para otro correo electrónico.";
                }

                double totalAntesDescuento = total;
                total = Math.round(total * (1.0 - (cuponAplicado.getPorcentajeDescuento() / 100.0)) * 100.0) / 100.0;
                notaCupon = " [Cupón aplicado: " + cuponAplicado.getCodigo() + " (-"
                        + cuponAplicado.getPorcentajeDescuento() + "%)]";
                textoConfirmacionCupon = String.format(" | Cupón VIP aplicado: %s (-%d%%, precio original $%.2f MXN)",
                        cuponAplicado.getCodigo(), cuponAplicado.getPorcentajeDescuento(), totalAntesDescuento);
            }

            String notasFinales = (request.notasPeticiones() != null ? request.notasPeticiones().trim() : "")
                    + notaCupon;
            // 5. Construir y guardar la reservación
            Reservacion reservacion = Reservacion.builder()
                    .folio(folio)
                    .nombreHuesped(request.nombreHuesped())
                    .telefonoHuesped(request.telefonoHuesped())
                    .correoHuesped(correoFinal)
                    .fechaLlegada(llegada)
                    .fechaSalida(salida)
                    .noches(noches)
                    .adultos(request.adultos() != null ? request.adultos() : 1)
                    .ninos(request.ninos() != null ? request.ninos() : 0)
                    .hotel(hotel)
                    .habitacion(habitacion)
                    .tarifaNoche(tarifaNoche)
                    .cargosExtra(0.0)
                    .total(total)
                    .pendiente(total)
                    .estatusPago("Pendiente")
                    .notasPeticiones(notasFinales.trim())
                    .usuario(usuario)
                    .build();

            emailService.enviarCorreoConfirmacion(request.correoHuesped(), reservacion);
            reservacionRepository.saveAndFlush(reservacion);
            if (cuponAplicado != null) {
                cuponAplicado.setUsado(true);
                cuponAplicado.setFolioReservacionCanjeada(folio);
                cuponDescuentoRepository.save(cuponAplicado);
            }

            // Validar si aplicó una tarifa estacional con instrucción obligatoria para el
            // LLM
            double totalBase = noches * tarifaNoche;
            String avisoTarifaDinamica = "";
            if (Math.abs(totalSinCupon - totalBase) > 0.01) {
                avisoTarifaDinamica = String.format(
                        " INSTRUCCIÓN OBLIGATORIA PARA EL ASISTENTE: Debes incluir en tu respuesta al usuario una nota visible indicando textualmente: '⚠️ Aviso de Tarifa: Las fechas seleccionadas incluyen tarifas especiales de temporada (Tarifa base normal: $%.2f MXN/noche, Total con ajuste estacional: $%.2f MXN).'",
                        tarifaNoche, total);
            }

            return String.format(
                    "¡Reservación creada con éxito! Folio: %s. Hotel: %s, Habitación: %s, Huésped: %s, Noches: %d, Total a pagar: $%.2f mxn.%s%s",
                    folio, hotel.getName(), habitacion.getNumero(), request.nombreHuesped(), noches, total,
                    textoConfirmacionCupon, avisoTarifaDinamica);

        } catch (Exception e) {
            return "Error al procesar la reservación en el sistema: " + e.getMessage();
        }
    }

    @Tool(description = "Verifica si un código de cupón de descuento o VIP es válido, su porcentaje de descuento y su vigencia antes de crear una reservación.")
    public String validarCuponDescuento(
            @org.springframework.ai.tool.annotation.ToolParam(description = "Código del cupón a validar (ej. AURORAVIP20)") String codigoCupon,
            @org.springframework.ai.tool.annotation.ToolParam(description = "Correo del huésped para verificar si el cupón es exclusivo", required = false) String correoHuesped) {
        if (codigoCupon == null || codigoCupon.isBlank()) {
            return "Error: Debes proporcionar un código de cupón.";
        }
        var opt = cuponDescuentoRepository.findByCodigoIgnoreCase(codigoCupon.trim());
        if (opt.isEmpty()) {
            return "El cupón '" + codigoCupon + "' no existe.";
        }
        var cupon = opt.get();
        if (Boolean.TRUE.equals(cupon.getUsado())) {
            return "El cupón '" + cupon.getCodigo() + "' ya fue utilizado en el folio "
                    + cupon.getFolioReservacionCanjeada() + ".";
        }
        if (cupon.getFechaExpiracion() != null && cupon.getFechaExpiracion().isBefore(LocalDate.now())) {
            return "El cupón '" + cupon.getCodigo() + "' expiró el " + cupon.getFechaExpiracion() + ".";
        }
        if (cupon.getCorreoAsociado() != null && !cupon.getCorreoAsociado().isBlank()
                && correoHuesped != null && !correoHuesped.isBlank()
                && !cupon.getCorreoAsociado().equalsIgnoreCase(correoHuesped.trim())) {
            return "El cupón '" + cupon.getCodigo() + "' está asignado a otro correo electrónico.";
        }
        return String.format("El cupón '%s' es VÁLIDO. Otorga un %d%% de descuento y vence el %s.",
                cupon.getCodigo(), cupon.getPorcentajeDescuento(), cupon.getFechaExpiracion());
    }

    // =========================================================================
    // NUEVA HERRAMIENTA: CONSULTAR DETALLES DE RESERVACIÓN POR FOLIO (PUNTO 1 y 3)
    // =========================================================================
    @Transactional
    @Tool(description = "Consulta y devuelve todos los detalles actuales de una reservación específica buscando por su código de folio (ej. RES-XXXXXX o GA-XXXX-XXXXX). Úsala SIEMPRE que el recepcionista, administrador o cliente pida ver los datos de una reservación o quiera saber qué tiene registrado antes de modificarla.")
    public String consultarReservacionPorFolio(
            @org.springframework.ai.tool.annotation.ToolParam(description = "Número o código de folio de la reservación a consultar") String folio) {
        try {
            if (folio == null || folio.isBlank()) {
                return "Error: Debes proporcionar un número de folio válido para consultar la reservación.";
            }

            Reservacion res = reservacionRepository.findByFolio(folio.trim());
            if (res == null) {
                return "No se encontró ninguna reservación registrada con el folio '" + folio + "'.";
            }

            String nombreHotel = res.getHotel() != null ? res.getHotel().getName() : "N/A";
            String numHabitacion = res.getHabitacion() != null ? res.getHabitacion().getNumero() : "N/A";
            String tipoHab = (res.getHabitacion() != null && res.getHabitacion().getTipoHabitacion() != null)
                    ? res.getHabitacion().getTipoHabitacion().getNombre()
                    : "General";
            double precioBase = (res.getHabitacion() != null && res.getHabitacion().getTipoHabitacion() != null)
                    ? res.getHabitacion().getTipoHabitacion().getPrecioBase()
                    : res.getTarifaNoche();

            int noches = res.getNoches() != null ? res.getNoches() : 1;
            double totalBase = noches * precioBase;
            double totalActual = res.getTotal() != null ? res.getTotal() : totalBase;

            String infoTarifa = String.format("Tarifa base por noche: $%.2f MXN | Total estancia: $%.2f MXN",
                    precioBase, totalActual);

            if (Math.abs(totalActual - totalBase) > 0.01 && res.getHabitacion() != null
                    && res.getHabitacion().getTipoHabitacion() != null) {
                Integer idTipo = res.getHabitacion().getTipoHabitacion().getId_tipo();
                List<com.proyecto_ing_software.proyecto.models.TarifaTemporada> temporadas = tarifaTemporadaRepository
                        .findTemporadasPorRangoYTipo(res.getFechaLlegada(), res.getFechaSalida(), idTipo);

                int nochesTemp = 0;
                LocalDate dia = res.getFechaLlegada();
                while (dia.isBefore(res.getFechaSalida())) {
                    for (com.proyecto_ing_software.proyecto.models.TarifaTemporada t : temporadas) {
                        if (!dia.isBefore(t.getFechaInicio()) && !dia.isAfter(t.getFechaFin())) {
                            nochesTemp++;
                            break;
                        }
                    }
                    dia = dia.plusDays(1);
                }

                if (nochesTemp > 0) {
                    int nochesNormales = noches - nochesTemp;
                    double costoNochesNormales = nochesNormales * precioBase;
                    double costoNochesTemporada = totalActual - costoNochesNormales;
                    double precioPorNocheTemporada = costoNochesTemporada / nochesTemp;
                    double aumentoPorNoche = precioPorNocheTemporada - precioBase;

                    infoTarifa += String.format(
                            " (Incluye Tarifa Mixta/Temporada: %d noche(s) a tarifa normal de $%.2f MXN y %d noche(s) a tarifa de temporada de $%.2f MXN/noche [+ $%.2f MXN extra por noche])",
                            nochesNormales, precioBase, nochesTemp, precioPorNocheTemporada, aumentoPorNoche);
                }
            }

            return String.format(
                    "Detalles actuales de la reservación [%s]:\n" +
                            "- Estatus de Estancia: %s\n" +
                            "- Estatus de Pago: %s (Pendiente: $%.2f MXN)\n" +
                            "- Huésped titular: %s\n" +
                            "- Teléfono: %s | Correo: %s\n" +
                            "- Sucursal (Hotel): %s\n" +
                            "- Habitación: %s (Categoría: %s)\n" +
                            "- Fecha de Llegada (Check-in): %s\n" +
                            "- Fecha de Salida (Check-out): %s (%d noches)\n" +
                            "- Ocupantes: %d Adulto(s), %d Niño(s)\n" +
                            "- Desglose Financiero: %s\n" +
                            "- Notas/Peticiones: %s",
                    res.getFolio(),
                    res.getEstatusEstancia() != null ? res.getEstatusEstancia() : "Confirmada",
                    res.getEstatusPago() != null ? res.getEstatusPago() : "Pendiente",
                    res.getPendiente() != null ? res.getPendiente() : 0.0,
                    res.getNombreHuesped(),
                    res.getTelefonoHuesped(),
                    res.getCorreoHuesped(),
                    nombreHotel,
                    numHabitacion,
                    tipoHab,
                    res.getFechaLlegada(),
                    res.getFechaSalida(),
                    noches,
                    res.getAdultos() != null ? res.getAdultos() : 1,
                    res.getNinos() != null ? res.getNinos() : 0,
                    infoTarifa,
                    (res.getNotasPeticiones() != null && !res.getNotasPeticiones().isBlank()) ? res.getNotasPeticiones()
                            : "Ninguna");
        } catch (Exception e) {
            return "Error al consultar el folio de la reservación: " + e.getMessage();
        }
    }

    @Transactional
    @Tool(description = "Aplica un código de cupón de descuento o VIP a una reservación YA EXISTENTE buscando por su folio. Actualiza el total, el saldo pendiente y las notas en la base de datos, y marca el cupón como utilizado. Úsala SIEMPRE que el usuario pida aplicar un cupón a una reservación que ya fue creada.")
    public String aplicarCuponAReservacion(
            @org.springframework.ai.tool.annotation.ToolParam(description = "Folio de la reservación existente (ej. RES-E034DE)") String folio,
            @org.springframework.ai.tool.annotation.ToolParam(description = "Código del cupón a aplicar (ej. AURORAVIP21)") String codigoCupon) {
        try {
            if (folio == null || folio.isBlank() || codigoCupon == null || codigoCupon.isBlank()) {
                return "Error: Debes proporcionar tanto el folio de la reservación como el código del cupón.";
            }

            Reservacion reservacion = reservacionRepository.findByFolio(folio.trim());
            if (reservacion == null) {
                return "Error: No se encontró ninguna reservación con el folio '" + folio + "'.";
            }

            if ("Cancelada".equalsIgnoreCase(reservacion.getEstatusEstancia())) {
                return "Error: No se puede aplicar un cupón a una reservación cancelada.";
            }

            if (reservacion.getNotasPeticiones() != null
                    && reservacion.getNotasPeticiones().contains("Cupón aplicado:")) {
                return "Error: Esta reservación ya tiene un cupón de descuento aplicado.";
            }

            String codigoLimpio = codigoCupon.trim().toUpperCase();
            var cuponOpt = cuponDescuentoRepository.findByCodigoIgnoreCase(codigoLimpio);

            if (cuponOpt.isEmpty()) {
                return "Error: El cupón '" + codigoLimpio + "' no existe.";
            }

            var cupon = cuponOpt.get();
            if (Boolean.TRUE.equals(cupon.getUsado())) {
                return "Error: El cupón '" + codigoLimpio + "' ya fue canjeado anteriormente.";
            }
            if (cupon.getFechaExpiracion() != null && cupon.getFechaExpiracion().isBefore(LocalDate.now())) {
                return "Error: El cupón '" + codigoLimpio + "' ha expirado.";
            }
            if (cupon.getCorreoAsociado() != null && !cupon.getCorreoAsociado().isBlank()
                    && reservacion.getCorreoHuesped() != null
                    && !cupon.getCorreoAsociado().equalsIgnoreCase(reservacion.getCorreoHuesped().trim())) {
                return "Error: El cupón '" + codigoLimpio + "' es exclusivo para otro correo electrónico.";
            }

            double totalAnterior = reservacion.getTotal() != null ? reservacion.getTotal() : 0.0;
            double descuento = Math.round(totalAnterior * (cupon.getPorcentajeDescuento() / 100.0) * 100.0) / 100.0;
            double nuevoTotal = Math.round((totalAnterior - descuento) * 100.0) / 100.0;

            double pendienteActual = reservacion.getPendiente() != null ? reservacion.getPendiente() : totalAnterior;
            double nuevoPendiente = Math.max(0.0, Math.round((pendienteActual - descuento) * 100.0) / 100.0);

            String notasActuales = reservacion.getNotasPeticiones() != null ? reservacion.getNotasPeticiones().trim()
                    : "";
            String notaCupon = "[Cupón aplicado: " + cupon.getCodigo() + " (-" + cupon.getPorcentajeDescuento() + "%)]";
            reservacion.setNotasPeticiones(notasActuales.isEmpty() ? notaCupon : notasActuales + " " + notaCupon);

            reservacion.setTotal(nuevoTotal);
            reservacion.setPendiente(nuevoPendiente);
            if (nuevoPendiente == 0.0) {
                reservacion.setEstatusPago("Pagado");
            }

            reservacionRepository.saveAndFlush(reservacion);

            cupon.setUsado(true);
            cupon.setFolioReservacionCanjeada(reservacion.getFolio());
            cuponDescuentoRepository.save(cupon);

            return String.format(
                    "¡Cupón %s (-%d%%) aplicado exitosamente en la base de datos al folio %s! Total anterior: $%.2f MXN | Descuento: -$%.2f MXN | Nuevo total a pagar: $%.2f MXN (Saldo pendiente: $%.2f MXN).",
                    cupon.getCodigo(), cupon.getPorcentajeDescuento(), reservacion.getFolio(),
                    totalAnterior, descuento, nuevoTotal, nuevoPendiente);

        } catch (Exception e) {
            return "Error al aplicar el cupón a la reservación: " + e.getMessage();
        }
    }

    @Transactional
    @Tool(description = "Modifica una reservación existente buscando por su folio. TODOS los campos son opcionales excepto el folio; si el usuario solo quiere cambiar un dato (como la habitación, fecha, adultos o nombre), envía únicamente ese dato y deja los demás en blanco o nulos.")
    public String actualizarReservacion(ActualizarReservacionRequest request) {
        System.out.println("--- INICIO DE ACTUALIZACIÓN ---");
        System.out.println("Folio recibido: " + request.folio());

        try {
            if (request.folio() == null || request.folio().isBlank()) {
                return "Error: Para actualizar una reservación es obligatorio proporcionar el número de folio.";
            }

            Reservacion reservacion = reservacionRepository.findByFolio(request.folio().trim());
            if (reservacion == null) {
                return "Error: No se encontró ninguna reservación registrada con el folio '" + request.folio() + "'.";
            }

            if ("Cancelada".equalsIgnoreCase(reservacion.getEstatusEstancia())) {
                return "Error: La reservación con folio " + request.folio()
                        + " se encuentra Cancelada y no puede ser modificada.";
            }

            // Actualizar datos personales y de ocupantes si se proporcionaron
            if (request.nombreHuesped() != null && !request.nombreHuesped().isBlank()) {
                reservacion.setNombreHuesped(request.nombreHuesped().trim());
            }
            if (request.telefonoHuesped() != null && !request.telefonoHuesped().isBlank()) {
                reservacion.setTelefonoHuesped(request.telefonoHuesped().trim());
            }
            if (request.correoHuesped() != null && !request.correoHuesped().isBlank()) {
                reservacion.setCorreoHuesped(request.correoHuesped().trim());
            }
            if (request.adultos() != null) {
                reservacion.setAdultos(request.adultos());
            }
            if (request.ninos() != null) {
                reservacion.setNinos(request.ninos());
            }
            if (request.notasPeticiones() != null && !request.notasPeticiones().isBlank()) {
                reservacion.setNotasPeticiones(request.notasPeticiones().trim());
            }

            Hoteles hotelActual = reservacion.getHotel();
            Habitaciones habitacionActual = reservacion.getHabitacion();

            boolean quiereCambiarHotel = request.nombreHotel() != null && !request.nombreHotel().isBlank();
            boolean quiereCambiarHabitacion = request.numeroHabitacion() != null
                    && !request.numeroHabitacion().isBlank();

            if (quiereCambiarHotel || quiereCambiarHabitacion) {
                Hoteles hotelACambiar = quiereCambiarHotel ? hotelesRepository.findAll().stream()
                        .filter(h -> h.getName().equalsIgnoreCase(request.nombreHotel()) ||
                                h.getName().toLowerCase().contains(request.nombreHotel().toLowerCase()))
                        .findFirst()
                        .orElse(null) : hotelActual;

                if (hotelACambiar == null) {
                    return "Error: No se encontró el hotel especificado.";
                }

                String numHabitacionBuscada = quiereCambiarHabitacion ? request.numeroHabitacion()
                        : habitacionActual.getNumero();

                Habitaciones nuevaHabitacion = habitacionesRepository.findAll().stream()
                        .filter(h -> h.getHotel().getId().equals(hotelACambiar.getId()) &&
                                (h.getNumero().equalsIgnoreCase(numHabitacionBuscada) ||
                                        h.getNumero().contains(numHabitacionBuscada)))
                        .findFirst()
                        .orElse(null);

                if (nuevaHabitacion == null) {
                    return "Error: No se encontró la habitación número '" + numHabitacionBuscada + "' en el hotel "
                            + hotelACambiar.getName() + ".";
                }

                if (!nuevaHabitacion.getId_habitacion().equals(habitacionActual.getId_habitacion())) {
                    if ("Mantenimiento".equalsIgnoreCase(nuevaHabitacion.getEstado())) {
                        return "Error: La habitación " + numHabitacionBuscada
                                + " se encuentra en Mantenimiento y no puede ser asignada.";
                    }

                    reservacion.setHotel(hotelACambiar);
                    reservacion.setHabitacion(nuevaHabitacion);
                    reservacion.setTarifaNoche(nuevaHabitacion.getTipoHabitacion().getPrecioBase());
                }
            }

            LocalDate llegada = (request.fechaLlegada() != null && !request.fechaLlegada().isBlank())
                    ? LocalDate.parse(request.fechaLlegada())
                    : reservacion.getFechaLlegada();

            LocalDate salida = (request.fechaSalida() != null && !request.fechaSalida().isBlank())
                    ? LocalDate.parse(request.fechaSalida())
                    : reservacion.getFechaSalida();

            LocalDate hoy = LocalDate.now();

            if (request.fechaLlegada() != null && !request.fechaLlegada().isBlank() && llegada.isBefore(hoy)) {
                return "Error: No se puede cambiar la fecha de llegada a una fecha pasada (" + llegada
                        + "). La fecha mínima permitida es hoy (" + hoy + ").";
            }

            if (!salida.isAfter(llegada)) {
                return "Error: La fecha de salida debe ser estrictamente posterior a la fecha de llegada.";
            }

            // Validar que no haya cruce de fechas con OTRA reservación activa en esa
            // habitación
            Habitaciones habFinal = reservacion.getHabitacion();
            boolean tieneCruce = reservacionRepository.findAll().stream()
                    .filter(res -> !res.getIdReservacion().equals(reservacion.getIdReservacion()))
                    .filter(res -> res.getEstatusEstancia() == null
                            || !res.getEstatusEstancia().equalsIgnoreCase("Cancelada"))
                    .filter(res -> res.getHabitacion() != null
                            && res.getHabitacion().getId_habitacion().equals(habFinal.getId_habitacion()))
                    .anyMatch(res -> llegada.isBefore(res.getFechaSalida()) && salida.isAfter(res.getFechaLlegada()));

            if (tieneCruce) {
                return "Error: La habitación " + habFinal.getNumero()
                        + " ya está ocupada o reservada en las fechas del " + llegada + " al " + salida + ".";
            }

            int noches = (int) ChronoUnit.DAYS.between(llegada, salida);
            double tarifaNoche = habFinal.getTipoHabitacion().getPrecioBase();
            double total = cotizadorService.calcularTotalEstancia(llegada, salida,
                    habFinal.getTipoHabitacion().getId_tipo(), tarifaNoche);

            reservacion.setTarifaNoche(tarifaNoche);
            reservacion.setFechaLlegada(llegada);
            reservacion.setFechaSalida(salida);
            reservacion.setNoches(noches);
            reservacion.setTotal(total);
            reservacion.setPendiente(total);

            reservacionRepository.save(reservacion);

            double totalBase = noches * tarifaNoche;
            String avisoTarifaDinamica = "";
            if (Math.abs(total - totalBase) > 0.01) {
                avisoTarifaDinamica = String.format(
                        " INSTRUCCIÓN OBLIGATORIA PARA EL ASISTENTE: Informa que las fechas incluyen tarifas especiales de temporada (Tarifa base normal: $%.2f MXN/noche, Total con ajuste estacional: $%.2f MXN).",
                        tarifaNoche, total);
            }

            return String.format(
                    "¡Reservación actualizada con éxito! Folio: %s. Hotel: %s, Habitación: %s, Huésped: %s, Llegada: %s, Salida: %s, Noches: %d, Total actualizado: $%.2f MXN.%s",
                    reservacion.getFolio(), reservacion.getHotel().getName(), habFinal.getNumero(),
                    reservacion.getNombreHuesped(), llegada, salida, noches, total, avisoTarifaDinamica);

        } catch (Exception e) {
            e.printStackTrace();
            return "Error al procesar la actualización de la reservación en el sistema: " + e.getMessage();
        }
    }

    // =========================================================================
    // PUNTO 2: CANCELACIÓN LÓGICA EN VEZ DE DELETE FÍSICO
    // =========================================================================
    @Transactional
    @Tool(description = "Cancela una reservación existente en el sistema buscando por su folio. No borra el registro de la base de datos, sino que cambia su estado de estancia a 'Cancelada' y libera la disponibilidad de la habitación.")
    public String eliminarReservacion(EliminarReservacionRequest request) {
        System.out.println("--- INICIO DE CANCELACIÓN DE RESERVACIÓN ---");
        System.out.println("Folio recibido para cancelar: " + request.folio());

        try {
            if (request.folio() == null || request.folio().isBlank()) {
                return "Error: Para cancelar una reservación es obligatorio proporcionar el número de folio.";
            }

            Reservacion reservacion = reservacionRepository.findByFolio(request.folio().trim());
            if (reservacion == null) {
                return "Error: No se encontró ninguna reservación registrada con el folio '" + request.folio() + "'.";
            }

            if ("Cancelada".equalsIgnoreCase(reservacion.getEstatusEstancia())) {
                return "Aviso: La reservación con folio " + request.folio()
                        + " ya se encontraba con estado 'Cancelada'.";
            }

            // Si la reserva ya tenía Check-In ("Hospedado"), pasamos el cuarto físico a
            // Disponible
            if ("Hospedado".equalsIgnoreCase(reservacion.getEstatusEstancia()) && reservacion.getHabitacion() != null) {
                Habitaciones hab = reservacion.getHabitacion();
                hab.setEstado("Disponible");
                habitacionesRepository.save(hab);
            }

            // Marcamos el estado como Cancelada conservando el historial en la BD
            reservacion.setEstatusEstancia("Cancelada");
            reservacion.setPendiente(0.0);
            reservacionRepository.saveAndFlush(reservacion);

            System.out.println("--- RESERVACIÓN MARCADA COMO CANCELADA EXITOSAMENTE ---");

            return String.format(
                    "¡Reservación con folio %s marcada como 'Cancelada' con éxito! El registro se mantiene en el historial con estatus Cancelada y las fechas de la habitación %s han quedado liberadas.",
                    reservacion.getFolio(),
                    reservacion.getHabitacion() != null ? reservacion.getHabitacion().getNumero() : "");

        } catch (Exception e) {
            e.printStackTrace();
            return "Error al procesar la cancelación de la reservación en el sistema: " + e.getMessage();
        }
    }

    // =========================================================================
    // PUNTO 3: DESGLOSE EXACTO DE PRECIO POR NOCHE CON TARIFA EXTRA / TEMPORADA
    // =========================================================================
    @Transactional
    @Tool(description = "Consulta la disponibilidad real de habitaciones evaluando un rango de fechas (llegada y salida) para evitar cruces. Devuelve el precio base por noche, el precio exacto por noche en días con tarifa extra de temporada y el total de la estancia.")
    public String consultarDisponibilidadPorFechas(DisponibilidadFechasRequest request) {
        try {
            if (request.fechaLlegada() == null || request.fechaLlegada().isBlank() ||
                    request.fechaSalida() == null || request.fechaSalida().isBlank()) {
                return "Error: Para consultar disponibilidad por fechas es obligatorio proporcionar la fecha de llegada y de salida.";
            }

            LocalDate nuevaLlegada = LocalDate.parse(request.fechaLlegada());
            LocalDate nuevaSalida = LocalDate.parse(request.fechaSalida());

            if (!nuevaSalida.isAfter(nuevaLlegada)) {
                return "Error: La fecha de salida debe ser posterior a la fecha de llegada.";
            }

            List<Habitaciones> habitacionesList = habitacionesRepository.findAll().stream()
                    .filter(h -> h.getHotel() != null && h.getHotel().getActivo())
                    .filter(h -> {
                        if (request.nombreHotel() == null || request.nombreHotel().isBlank())
                            return true;
                        return h.getHotel().getName().toLowerCase().contains(request.nombreHotel().toLowerCase());
                    })
                    .toList();

            // Filtramos para ignorar las reservaciones que están "Cancelada"
            List<Reservacion> reservacionesActivas = reservacionRepository.findAll().stream()
                    .filter(res -> res.getEstatusEstancia() == null
                            || !res.getEstatusEstancia().equalsIgnoreCase("Cancelada"))
                    .toList();

            StringBuilder resultado = new StringBuilder(
                    "Habitaciones disponibles del " + nuevaLlegada + " al " + nuevaSalida + ":\n");
            int contador = 0;

            java.util.Map<Integer, Double> cacheTotalesPorTipo = new java.util.HashMap<>();

            for (Habitaciones hab : habitacionesList) {
                if ("Mantenimiento".equalsIgnoreCase(hab.getEstado())) {
                    continue;
                }

                boolean tieneCruce = false;
                for (Reservacion res : reservacionesActivas) {
                    if (res.getHabitacion() != null
                            && res.getHabitacion().getId_habitacion().equals(hab.getId_habitacion())) {
                        LocalDate resLlegada = res.getFechaLlegada();
                        LocalDate resSalida = res.getFechaSalida();

                        if (nuevaLlegada.isBefore(resSalida) && nuevaSalida.isAfter(resLlegada)) {
                            tieneCruce = true;
                            break;
                        }
                    }
                }

                if (!tieneCruce) {
                    contador++;
                    double precioBase = hab.getTipoHabitacion() != null ? hab.getTipoHabitacion().getPrecioBase() : 0.0;
                    int noches = (int) ChronoUnit.DAYS.between(nuevaLlegada, nuevaSalida);
                    double totalBase = noches * precioBase;

                    double totalDinamico = totalBase;
                    int nochesTemporada = 0;
                    String detallesTemporadaTexto = "";

                    if (hab.getTipoHabitacion() != null) {
                        Integer idTipo = hab.getTipoHabitacion().getId_tipo();
                        totalDinamico = cacheTotalesPorTipo.computeIfAbsent(idTipo,
                                k -> cotizadorService.calcularTotalEstancia(nuevaLlegada, nuevaSalida, k, precioBase));

                        if (Math.abs(totalDinamico - totalBase) > 0.01) {
                            List<com.proyecto_ing_software.proyecto.models.TarifaTemporada> temporadas = tarifaTemporadaRepository
                                    .findTemporadasPorRangoYTipo(nuevaLlegada, nuevaSalida, idTipo);

                            LocalDate diaActual = nuevaLlegada;
                            while (diaActual.isBefore(nuevaSalida)) {
                                for (com.proyecto_ing_software.proyecto.models.TarifaTemporada t : temporadas) {
                                    if (!diaActual.isBefore(t.getFechaInicio())
                                            && !diaActual.isAfter(t.getFechaFin())) {
                                        nochesTemporada++;
                                        break;
                                    }
                                }
                                diaActual = diaActual.plusDays(1);
                            }

                            if (nochesTemporada > 0) {
                                int nochesBase = noches - nochesTemporada;
                                double subtotalNochesBase = nochesBase * precioBase;
                                double subtotalNochesTemporada = totalDinamico - subtotalNochesBase;
                                double precioNocheTemporada = subtotalNochesTemporada / nochesTemporada;
                                double cargoExtraPorNoche = precioNocheTemporada - precioBase;
                                double porcentajeExtra = (precioBase > 0) ? ((cargoExtraPorNoche / precioBase) * 100.0)
                                        : 0.0;

                                detallesTemporadaTexto = String.format(
                                        " | ⚠️ TARIFA MIXTA/TEMPORADA APLICADA (Obligatorio desglosar al usuario: %d noche(s) a tarifa base de $%.2f MXN/noche = $%.2f MXN; y %d noche(s) con tarifa de temporada a $%.2f MXN/noche [+ $%.2f MXN / +%.1f%% extra por noche] = $%.2f MXN)",
                                        nochesBase, precioBase, subtotalNochesBase,
                                        nochesTemporada, precioNocheTemporada, cargoExtraPorNoche, porcentajeExtra,
                                        subtotalNochesTemporada);
                            }
                        }
                    }

                    resultado.append(
                            String.format(
                                    "- Hotel: %s | Habitación: %s | Tipo: %s | Tarifa base normal: $%.2f MXN/noche | Total final por %d noches: $%.2f MXN%s\n",
                                    hab.getHotel().getName(),
                                    hab.getNumero(),
                                    hab.getTipoHabitacion() != null ? hab.getTipoHabitacion().getNombre() : "General",
                                    precioBase,
                                    noches,
                                    totalDinamico,
                                    detallesTemporadaTexto));
                }
            }

            if (contador == 0) {
                return "Lo siento, no hay habitaciones disponibles para las fechas del " + nuevaLlegada + " al "
                        + nuevaSalida + ". Todas se encuentran ocupadas o en mantenimiento en ese periodo.";
            }

            return resultado.toString();

        } catch (Exception e) {
            return "Error al calcular la disponibilidad por fechas: " + e.getMessage();
        }
    }
}