package com.proyecto_ing_software.proyecto.dto;

import jakarta.validation.constraints.NotBlank;

public record ActualizarReservacionRequest(
        @NotBlank String folio, // Indispensable para saber qué reservación buscar
        String nombreHuesped,
        String telefonoHuesped,
        String correoHuesped,
        String nombreHotel,
        String numeroHabitacion,
        String fechaLlegada,
        String fechaSalida,
        Integer adultos,
        Integer ninos,
        String notasPeticiones) {
}