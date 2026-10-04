package com.proyecto_ing_software.proyecto.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity 
@Table(name = "Hoteles",
    uniqueConstraints = {
        @UniqueConstraint(columnNames = {"telefono", "direccion", "nombre"})})

@Getter 
@Setter 
@NoArgsConstructor 
@AllArgsConstructor 
@Builder 

public class Hoteles {
    @Id 
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id_hotel;

    @Column (name = "nombre", nullable = false, length = 50)
    private String name;

    @Column(name = "direccion", nullable = false, length = 200)
    private String direccion;

    @Column (name = "ciudad", nullable = false, length = 100)
    private String ciudad;

    @Column(name = "telefono", nullable = false, length = 20)
    private String telefono;

    @Column(name = "email", nullable = false, length = 100)
    private String email;

    @Column(name = "activo", nullable = false)
    private Boolean activo;
}
