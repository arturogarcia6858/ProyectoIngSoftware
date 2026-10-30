package com.proyecto_ing_software.proyecto.dto;

public record CrearReservacionRequest(
                Long idUsuario,
                String nombreHuesped,
                String telefonoHuesped,
                String correoHuesped,
                String nombreHotel,
                String numeroHabitacion,
                String fechaLlegada, // Formato "YYYY-MM-DD"
                String fechaSalida, // Formato "YYYY-MM-DD"
                Integer adultos,
                Integer ninos,
                String notasPeticiones) {
}