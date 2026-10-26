package com.proyecto_ing_software.proyecto.dto;

import jakarta.validation.constraints.NotBlank;

public record DisponibilidadFechasRequest(
        String nombreHotel, // Opcional
        @NotBlank String fechaLlegada,
        @NotBlank String fechaSalida) {
}