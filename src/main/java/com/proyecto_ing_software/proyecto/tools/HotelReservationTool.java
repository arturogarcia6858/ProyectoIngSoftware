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
                    .notasPeticiones(request.notasPeticiones())
                    .usuario(usuario)
                    .build();

            emailService.enviarCorreoConfirmacion(request.correoHuesped(), reservacion);
            reservacionRepository.saveAndFlush(reservacion);

            // Validar si aplicó una tarifa estacional con instrucción obligatoria para el
            // LLM
            double totalBase = noches * tarifaNoche;
            String avisoTarifaDinamica = "";
            if (Math.abs(total - totalBase) > 0.01) {
                avisoTarifaDinamica = String.format(
                        " INSTRUCCIÓN OBLIGATORIA PARA EL ASISTENTE: Debes incluir en tu respuesta al usuario una nota visible indicando textualmente: '⚠️ Aviso de Tarifa: Las fechas seleccionadas incluyen tarifas especiales de temporada (Tarifa base normal: $%.2f MXN/noche, Total con ajuste estacional: $%.2f MXN).'",
                        tarifaNoche, total);
            }

            return String.format(
                    "¡Reservación creada con éxito! Folio: %s. Hotel: %s, Habitación: %s, Huésped: %s, Noches: %d, Total a pagar: $%.2f mxn.%s",
                    folio, hotel.getName(), habitacion.getNumero(), request.nombreHuesped(), noches, total,
                    avisoTarifaDinamica);

        } catch (Exception e) {
            return "Error al procesar la reservación en el sistema: " + e.getMessage();
        }
    }

    @Transactional
    @Tool(description = "Modifica una reservación existente buscando por su folio. TODOS los campos son opcionales excepto el folio; si el usuario solo quiere cambiar un dato (como la habitación, fecha o nombre), envía únicamente ese dato y deja los demás en blanco o nulos.")
    public String actualizarReservacion(ActualizarReservacionRequest request) {
        System.out.println("--- INICIO DE ACTUALIZACIÓN ---");
        System.out.println("Folio recibido: " + request.folio());
        System.out.println("Habitación solicitada: " + request.numeroHabitacion());
        System.out.println("Hotel solicitado: " + request.nombreHotel());

        try {
            if (request.folio() == null || request.folio().isBlank()) {
                return "Error: Para actualizar una reservación es obligatorio proporcionar el número de folio.";
            }

            Reservacion reservacion = reservacionRepository.findByFolio(request.folio());
            if (reservacion == null) {
                System.out.println("DEBUG: No se encontró la reservación con folio: " + request.folio());
                return "Error: No se encontró ninguna reservación registrada con el folio '" + request.folio() + "'.";
            }

            // ... (tus actualizaciones de datos personales) ...

            Hoteles hotelActual = reservacion.getHotel();
            Habitaciones habitacionActual = reservacion.getHabitacion();

            boolean quiereCambiarHotel = request.nombreHotel() != null && !request.nombreHotel().isBlank();
            boolean quiereCambiarHabitacion = request.numeroHabitacion() != null
                    && !request.numeroHabitacion().isBlank();

            double tarifaNoche = habitacionActual.getTipoHabitacion().getPrecioBase();

            System.out.println("¿Quiere cambiar hotel?: " + quiereCambiarHotel);
            System.out.println("¿Quiere cambiar habitación?: " + quiereCambiarHabitacion);

            if (quiereCambiarHotel || quiereCambiarHabitacion) {
                Hoteles hotelACambiar = quiereCambiarHotel ? hotelesRepository.findAll().stream()
                        .filter(h -> h.getName().equalsIgnoreCase(request.nombreHotel()) ||
                                h.getName().toLowerCase().contains(request.nombreHotel().toLowerCase()))
                        .findFirst()
                        .orElse(null) : hotelActual;

                if (hotelACambiar == null) {
                    System.out.println("DEBUG: Hotel no encontrado.");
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
                    System.out.println("DEBUG: Habitación '" + numHabitacionBuscada + "' no encontrada en el hotel "
                            + hotelACambiar.getName());
                    return "Error: No se encontró la habitación número '" + numHabitacionBuscada + "' en el hotel "
                            + hotelACambiar.getName() + ".";
                }

                System.out.println("Habitación encontrada en BD: " + nuevaHabitacion.getNumero() + " | Estado actual: "
                        + nuevaHabitacion.getEstado());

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

            // Fechas y costos
            // 4. Actualizar fechas y recalcular costos
            LocalDate llegada = (request.fechaLlegada() != null && !request.fechaLlegada().isBlank())
                    ? LocalDate.parse(request.fechaLlegada())
                    : reservacion.getFechaLlegada();

            LocalDate salida = (request.fechaSalida() != null && !request.fechaSalida().isBlank())
                    ? LocalDate.parse(request.fechaSalida())
                    : reservacion.getFechaSalida();

            LocalDate hoy = LocalDate.now();

            // Si el usuario intentó modificar la fecha de llegada a una en el pasado:
            if (request.fechaLlegada() != null && !request.fechaLlegada().isBlank() && llegada.isBefore(hoy)) {
                return "Error: No se puede cambiar la fecha de llegada a una fecha pasada (" + llegada
                        + "). La fecha mínima permitida es hoy (" + hoy + ").";
            }

            if (!salida.isAfter(llegada)) {
                return "Error: La fecha de salida debe ser estrictamente posterior a la fecha de llegada.";
            }

            int noches = (int) ChronoUnit.DAYS.between(llegada, salida);
            double total = cotizadorService.calcularTotalEstancia(llegada, salida,
                    reservacion.getHabitacion().getTipoHabitacion().getId_tipo(), reservacion.getTarifaNoche());

            reservacion.setFechaLlegada(llegada);
            reservacion.setFechaSalida(salida);
            reservacion.setNoches(noches);
            reservacion.setTotal(total);
            reservacion.setPendiente(total);

            reservacionRepository.save(reservacion);
            System.out.println("--- ACTUALIZACIÓN EXITOSA EN BD ---");

            // Validar si aplicó una tarifa estacional con instrucción obligatoria para el
            // LLM
            double totalBase = noches * tarifaNoche;
            String avisoTarifaDinamica = "";
            if (Math.abs(total - totalBase) > 0.01) {
                avisoTarifaDinamica = String.format(
                        " INSTRUCCIÓN OBLIGATORIA PARA EL ASISTENTE: Debes incluir en tu respuesta al usuario una nota visible indicando textualmente: '⚠️ Aviso de Tarifa: Las fechas seleccionadas incluyen tarifas especiales de temporada (Tarifa base normal: $%.2f MXN/noche, Total con ajuste estacional: $%.2f MXN).'",
                        tarifaNoche, total);
            }

            return String.format(
                    "¡Reservación creada con éxito! Folio: %s. Hotel: %s, Habitación: %s, Huésped: %s, Noches: %d, Total a pagar: $%.2f mxn.%s",
                    request.folio(), hotelActual.getName(), habitacionActual.getNumero(), request.nombreHuesped(),
                    noches, total,
                    avisoTarifaDinamica);

        } catch (Exception e) {
            // IMPRIMIR EL ERROR REAL EN LA TERMINAL PARA VERLO
            System.out.println("EXCEPCIÓN CAPTURADA EN ACTUALIZAR:");
            e.printStackTrace();
            return "Error al procesar la actualización de la reservación en el sistema: " + e.getMessage();
        }
    }

    @Transactional
    @Tool(description = "Elimina o cancela una reservación existente en el sistema buscando por su folio. Libera automáticamente la habitación asociada cambiándola a estatus Disponible.")
    public String eliminarReservacion(EliminarReservacionRequest request) {
        System.out.println("--- INICIO DE ELIMINACIÓN ---");
        System.out.println("Folio recibido para eliminar: " + request.folio());

        try {
            if (request.folio() == null || request.folio().isBlank()) {
                return "Error: Para eliminar una reservación es obligatorio proporcionar el número de folio.";
            }

            // 1. Buscar la reservación por su folio
            Reservacion reservacion = reservacionRepository.findByFolio(request.folio());
            if (reservacion == null) {
                System.out.println("DEBUG: No se encontró la reservación con folio: " + request.folio());
                return "Error: No se encontró ninguna reservación registrada con el folio '" + request.folio() + "'.";
            }

            // 3. Eliminar la reservación de la base de datos
            reservacionRepository.delete(reservacion);
            reservacionRepository.flush(); // Forzar sincronización inmediata con la BD
            System.out.println("--- RESERVACIÓN ELIMINADA EXITOSAMENTE ---");

            return String.format(
                    "¡Reservación con folio %s cancelada y eliminada con éxito del sistema. La habitación ha quedado disponible.",
                    request.folio());

        } catch (Exception e) {
            System.out.println("EXCEPCIÓN CAPTURADA EN ELIMINAR:");
            e.printStackTrace();
            return "Error al procesar la eliminación de la reservación en el sistema: " + e.getMessage();
        }
    }

    @Transactional
    @Tool(description = "Consulta la disponibilidad real de habitaciones evaluando un rango de fechas (llegada y salida) para evitar cruces. Incluye tanto las habitaciones libres como las que se liberan antes de la fecha de llegada solicitada.")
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

            // 1. Obtener todas las habitaciones activas (filtrando por hotel si se
            // especificó)
            List<Habitaciones> habitacionesList = habitacionesRepository.findAll().stream()
                    .filter(h -> h.getHotel() != null && h.getHotel().getActivo())
                    .filter(h -> {
                        if (request.nombreHotel() == null || request.nombreHotel().isBlank())
                            return true;
                        return h.getHotel().getName().toLowerCase().contains(request.nombreHotel().toLowerCase());
                    })
                    .toList();

            // 2. Obtener todas las reservaciones actuales del sistema para evaluar cruces
            List<Reservacion> reservacionesActivas = reservacionRepository.findAll();

            StringBuilder resultado = new StringBuilder(
                    "Habitaciones disponibles del " + nuevaLlegada + " al " + nuevaSalida + ":\n");
            int contador = 0;

            // CACHÉ EN MEMORIA: Guarda el total ya calculado por cada id_tipo de habitación
            java.util.Map<Integer, Double> cacheTotalesPorTipo = new java.util.HashMap<>();

            for (Habitaciones hab : habitacionesList) {
                // Si la habitación está en Mantenimiento, la descartamos de inmediato
                if ("Mantenimiento".equalsIgnoreCase(hab.getEstado())) {
                    continue;
                }

                // 3. Verificar si la habitación tiene algún cruce de fechas con reservaciones
                // existentes
                boolean tieneCruce = false;

                for (Reservacion res : reservacionesActivas) {
                    // Comprobar si la reservación pertenece a esta misma habitación
                    if (res.getHabitacion() != null
                            && res.getHabitacion().getId_habitacion().equals(hab.getId_habitacion())) {
                        LocalDate resLlegada = res.getFechaLlegada();
                        LocalDate resSalida = res.getFechaSalida();

                        // Condición matemática de cruce de fechas:
                        // Hay cruce si la nueva llegada es anterior a la salida existente Y la nueva
                        // salida es posterior a la llegada existente.
                        // (nuevaLlegada < resSalida) AND (nuevaSalida > resLlegada)
                        if (nuevaLlegada.isBefore(resSalida) && nuevaSalida.isAfter(resLlegada)) {
                            tieneCruce = true;
                            break;
                        }
                    }
                }

                // 4. Si NO hay cruce, calculamos el total real del periodo (usando caché por
                // categoría)
                if (!tieneCruce) {
                    contador++;
                    double precioBase = hab.getTipoHabitacion() != null ? hab.getTipoHabitacion().getPrecioBase() : 0.0;
                    int noches = (int) ChronoUnit.DAYS.between(nuevaLlegada, nuevaSalida);
                    double totalBase = noches * precioBase;

                    double totalDinamico = totalBase;
                    int nochesTemporada = 0;

                    if (hab.getTipoHabitacion() != null) {
                        Integer idTipo = hab.getTipoHabitacion().getId_tipo();
                        // Reutilizar caché total
                        totalDinamico = cacheTotalesPorTipo.computeIfAbsent(idTipo,
                                k -> cotizadorService.calcularTotalEstancia(nuevaLlegada, nuevaSalida, k, precioBase));

                        // Calcular cuántas noches son de temporada alta para el desglose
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
                        }
                    }

                    String etiquetaTemporada = "";
                    if (nochesTemporada > 0) {
                        int nochesBase = noches - nochesTemporada;
                        etiquetaTemporada = String.format(
                                " | ⚠️ TARIFA MIXTA (Obligatorio explicar: %d noches a tarifa base y %d noches a tarifa especial de temporada)",
                                nochesBase, nochesTemporada);
                    }

                    resultado.append(
                            String.format(
                                    "- Hotel: %s | Habitación: %s | Tipo: %s | Tarifa base oficial: $%.2f mxn | Total final por %d noches: $%.2f mxn%s\n",
                                    hab.getHotel().getName(),
                                    hab.getNumero(),
                                    hab.getTipoHabitacion() != null ? hab.getTipoHabitacion().getNombre() : "General",
                                    precioBase,
                                    noches,
                                    totalDinamico,
                                    etiquetaTemporada));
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