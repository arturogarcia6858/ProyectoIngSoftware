package com.proyecto_ing_software.proyecto.models;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "reservaciones")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Reservacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idReservacion;

    @Column(unique = true, length = 50)
    private String folio;

    // Fecha en que se hizo la reservación
    @Builder.Default
    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion = LocalDateTime.now();

    @Column(name = "nombre_huesped", nullable = false, length = 150)
    private String nombreHuesped;

    @Column(name = "telefono_huesped", length = 20)
    private String telefonoHuesped;

    @Column(name = "correo_huesped", length = 100)
    private String correoHuesped;

    @Column(name = "fecha_llegada", nullable = false)
    private LocalDate fechaLlegada;

    @Column(name = "fecha_salida", nullable = false)
    private LocalDate fechaSalida;

    @Column(name = "noches", nullable = false)
    private Integer noches;

    @Column(name = "adultos", nullable = false)
    private Integer adultos;

    @Column(name = "ninos", nullable = false)
    private Integer ninos;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_hotel", nullable = false)
    private Hoteles hotel;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_habitacion", nullable = false)
    private Habitaciones habitacion;

    /**
     * NUEVO: Relación opcional con el usuario.
     * Si el cliente se registró y reservó en línea, apunta a su ID.
     * Si la reserva la hizo el recepcionista en mostrador/teléfono, queda en null.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario", nullable = true)
    private Usuario usuario;

    @Column(name = "notas_peticiones", columnDefinition = "TEXT")
    private String notasPeticiones;

    @Column(name = "tarifa_noche", nullable = false)
    private Double tarifaNoche;

    @Column(name = "cargos_extra")
    private Double cargosExtra = 0.0;

    @Column(name = "total", nullable = false)
    private Double total;

    @Column(name = "pendiente", nullable = false)
    private Double pendiente;

    @Column(name = "estatus_pago", nullable = false, length = 20)
    private String estatusPago;

    @Builder.Default
    @Column(name = "estatus_estancia", length = 30)
    private String estatusEstancia = "Confirmada"; // "Confirmada", "Hospedado", "Finalizada", "Cancelada"

    @OneToMany(mappedBy = "reservacion", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Pago> pagos = new ArrayList<>();

    public void agregarPago(Pago pago) {
        pagos.add(pago);
        pago.setReservacion(this);
    }
}