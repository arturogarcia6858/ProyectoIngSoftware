package com.proyecto_ing_software.proyecto.dto;

import jakarta.validation.constraints.NotBlank;

public record EliminarReservacionRequest(
        @NotBlank String folio) {
}