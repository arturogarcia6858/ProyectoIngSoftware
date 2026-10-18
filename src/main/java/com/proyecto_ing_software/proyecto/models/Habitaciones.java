package com.proyecto_ing_software.proyecto.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "Habitaciones",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = {"id_hotel", "numero"}) // <-- Combinación única por hotel y número
        }
)

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder


public class Habitaciones {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id_habitacion;

    @Column(name = "numero", nullable = false, length = 50)
    private String numero;

    @Column(name = "piso", nullable = false)
    private Integer piso;

    @Column(name = "estado", nullable = false, length = 100)
    private String estado;

    @ManyToOne
    @JoinColumn(name = "id_hotel", nullable = false)
    private Hoteles hotel;


    @ManyToOne
    @JoinColumn(name = "id_tipo", nullable = false)
    private Tipos_Habitacion tipoHabitacion;
}
