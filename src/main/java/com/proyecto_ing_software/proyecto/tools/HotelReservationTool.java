package com.proyecto_ing_software.proyecto.tools;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import com.proyecto_ing_software.proyecto.dto.ActualizarReservacionRequest;
import com.proyecto_ing_software.proyecto.dto.CrearReservacionRequest;
import com.proyecto_ing_software.proyecto.dto.EliminarReservacionRequest;
import com.proyecto_ing_software.proyecto.models.Habitaciones;
import com.proyecto_ing_software.proyecto.models.Hoteles;
import com.proyecto_ing_software.proyecto.models.Reservacion;
import com.proyecto_ing_software.proyecto.repository.HabitacionesRepository;
import com.proyecto_ing_software.proyecto.repository.HotelesRepository;
import com.proyecto_ing_software.proyecto.repository.ReservacionRepository;

import jakarta.transaction.Transactional;

@Component
public class HotelReservationTool {

    private final ReservacionRepository reservacionRepository;
    private final HotelesRepository hotelesRepository;
    private final HabitacionesRepository habitacionesRepository;

    public HotelReservationTool(ReservacionRepository reservacionRepository,
            HotelesRepository hotelesRepository,
            HabitacionesRepository habitacionesRepository) {
        this.reservacionRepository = reservacionRepository;
        this.hotelesRepository = hotelesRepository;
        this.habitacionesRepository = habitacionesRepository;
    }

    @Tool(description = "Crea una nueva reservación de hotel en el sistema cuando el usuario proporciona todos los datos necesarios (nombre, teléfono, correo, hotel, habitación, fechas de llegada y salida, adultos y niños). Verifica disponibilidad y calcula costos automáticamente.")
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

            // VALIDACIÓN ESTRICTA DE ESTADO (Únicamente DISPONIBLE)
            if (!"Disponible".equalsIgnoreCase(habitacion.getEstado())) {
                return "Error: La habitación " + request.numeroHabitacion()
                        + " no se encuentra disponible (Su estatus actual es: " + habitacion.getEstado() + "). " +
                        "Recuerde que solo se pueden reservar habitaciones con estatus DISPONIBLE (las que están ocupadas o en mantenimiento no se permiten).";
            }

            // 3. Calcular fechas, noches y costos
            LocalDate llegada = LocalDate.parse(request.fechaLlegada());
            LocalDate salida = LocalDate.parse(request.fechaSalida());

            if (!salida.isAfter(llegada)) {
                return "Error: La fecha de salida debe ser posterior a la fecha de llegada.";
            }

            int noches = (int) ChronoUnit.DAYS.between(llegada, salida);
            double tarifaNoche = habitacion.getTipoHabitacion().getPrecioBase();
            double total = noches * tarifaNoche;

            // Generar folio único
            String folio = "RES-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

            // 4. Construir y guardar la reservación
            Reservacion reservacion = Reservacion.builder()
                    .folio(folio)
                    .nombreHuesped(request.nombreHuesped())
                    .telefonoHuesped(request.telefonoHuesped())
                    .correoHuesped(request.correoHuesped())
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
                    .build();

            reservacionRepository.saveAndFlush(reservacion);

            // Cambiar estado de la habitación a Ocupada
            habitacion.setEstado("Ocupada");
            habitacionesRepository.save(habitacion);

            return String.format(
                    "¡Reservación creada con éxito! Folio: %s. Hotel: %s, Habitación: %s, Huésped: %s, Noches: %d, Total a pagar: $%.2f mxn.",
                    folio, hotel.getName(), habitacion.getNumero(), request.nombreHuesped(), noches, total);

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
                    if (!"Disponible".equalsIgnoreCase(nuevaHabitacion.getEstado())) {
                        System.out.println("DEBUG: La habitación no está disponible, su estado es: "
                                + nuevaHabitacion.getEstado());
                        return "Error: La habitación " + numHabitacionBuscada
                                + " no se encuentra disponible (Su estatus actual es: " + nuevaHabitacion.getEstado()
                                + ").";
                    }

                    // Liberar anterior
                    habitacionActual.setEstado("Disponible");
                    habitacionesRepository.save(habitacionActual);

                    // Ocupar nueva
                    nuevaHabitacion.setEstado("Ocupada");
                    habitacionesRepository.save(nuevaHabitacion);

                    reservacion.setHotel(hotelACambiar);
                    reservacion.setHabitacion(nuevaHabitacion);
                    reservacion.setTarifaNoche(nuevaHabitacion.getTipoHabitacion().getPrecioBase());
                }
            }

            // Fechas y costos
            LocalDate llegada = (request.fechaLlegada() != null && !request.fechaLlegada().isBlank())
                    ? LocalDate.parse(request.fechaLlegada())
                    : reservacion.getFechaLlegada();

            LocalDate salida = (request.fechaSalida() != null && !request.fechaSalida().isBlank())
                    ? LocalDate.parse(request.fechaSalida())
                    : reservacion.getFechaSalida();

            if (!salida.isAfter(llegada)) {
                return "Error: La fecha de salida debe ser estrictamente posterior a la fecha de llegada.";
            }

            int noches = (int) ChronoUnit.DAYS.between(llegada, salida);
            double total = noches * reservacion.getTarifaNoche();

            reservacion.setFechaLlegada(llegada);
            reservacion.setFechaSalida(salida);
            reservacion.setNoches(noches);
            reservacion.setTotal(total);
            reservacion.setPendiente(total);

            reservacionRepository.save(reservacion);
            System.out.println("--- ACTUALIZACIÓN EXITOSA EN BD ---");

            return String.format(
                    "¡Reservación actualizada con éxito! Folio: %s. Huésped: %s, Hotel: %s, Habitación: %s, Fechas: %s al %s (%d noches), Nuevo Total: $%.2f mxn.",
                    reservacion.getFolio(), reservacion.getNombreHuesped(), reservacion.getHotel().getName(),
                    reservacion.getHabitacion().getNumero(), llegada, salida, noches, total);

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

            // 2. Liberar la habitación asociada (cambiar su estado a Disponible)
            Habitaciones habitacion = reservacion.getHabitacion();
            if (habitacion != null) {
                habitacion.setEstado("Disponible");
                habitacionesRepository.save(habitacion);
                System.out.println("DEBUG: Habitación " + habitacion.getNumero() + " liberada a estatus Disponible.");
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
}