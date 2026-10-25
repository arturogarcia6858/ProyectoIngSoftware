package com.proyecto_ing_software.proyecto.tools;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import com.proyecto_ing_software.proyecto.dto.CrearReservacionRequest;
import com.proyecto_ing_software.proyecto.models.Habitaciones;
import com.proyecto_ing_software.proyecto.models.Hoteles;
import com.proyecto_ing_software.proyecto.models.Reservacion;
import com.proyecto_ing_software.proyecto.repository.HabitacionesRepository;
import com.proyecto_ing_software.proyecto.repository.HotelesRepository;
import com.proyecto_ing_software.proyecto.repository.ReservacionRepository;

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

            if (!"Disponible".equalsIgnoreCase(habitacion.getEstado())) {
                return "Error: La habitación " + request.numeroHabitacion()
                        + " no se encuentra disponible actualmente (Estado: " + habitacion.getEstado() + ").";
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
                    .estatusPago("Pendiente") // O el campo que manejes
                    .notasPeticiones(request.notasPeticiones())
                    .build();

            reservacionRepository.save(reservacion);

            // Opcional: Cambiar estado de la habitación a Ocupada o Reservada según tu
            // lógica de negocio
            habitacion.setEstado("Ocupada");
            habitacionesRepository.save(habitacion);

            return String.format(
                    "¡Reservación creada con éxito! Folio: %s. Hotel: %s, Habitación: %s, Huésped: %s, Noches: %d, Total a pagar: $%.2f mxn.",
                    folio, hotel.getName(), habitacion.getNumero(), request.nombreHuesped(), noches, total);

        } catch (Exception e) {
            return "Error al procesar la reservación en el sistema: " + e.getMessage();
        }
    }
}