package com.proyecto_ing_software.proyecto.models;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Entity
@DiscriminatorValue("Transferencia")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class PagoTransferencia extends Pago {

    private String bancoOrigen; // Ej: "BBVA"
    private String claveRastreo; // Ej: "Número SPEI"

    // Getters y Setters
}