package com.proyecto_ing_software.proyecto.dto;

public record HabitacionPrecioInfo(
    String hotel,
    String numeroHabitacion,
    String tipoHabitacion,
    String capacidad,
    Double precioBase
) {}