package com.proyecto_ing_software.proyecto.models;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "tarifas_temporada")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TarifaTemporada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idTarifa;

    @ManyToOne
    @JoinColumn(name = "id_tipo_habitacion", nullable = false)
    private Tipos_Habitacion tipoHabitacion;

    @Column(nullable = false)
    private LocalDate fechaInicio;

    @Column(nullable = false)
    private LocalDate fechaFin;

    @Column(nullable = false)
    private Double precioNoche;

    @Column(nullable = false)
    private String nombreTemporada; // Ej: "Invierno 2026", "Semana Santa"
}