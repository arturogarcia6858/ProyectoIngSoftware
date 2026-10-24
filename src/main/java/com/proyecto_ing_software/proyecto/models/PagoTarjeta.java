package com.proyecto_ing_software.proyecto.models;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Entity
@DiscriminatorValue("Tarjeta")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class PagoTarjeta extends Pago {

    private String terminacionTarjeta; // Ej: "4125"
    private String tipoTarjeta; // Ej: "Visa"
    private String codigoAutorizacion; // Ej: "No. de aprobación"

    // Getters y Setters
}