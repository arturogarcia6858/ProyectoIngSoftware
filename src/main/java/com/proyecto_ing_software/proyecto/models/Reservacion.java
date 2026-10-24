package com.proyecto_ing_software.proyecto.models;

import java.time.LocalDate;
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

    // Folio generado automáticamente o en el backend
    @Column(unique = true, length = 50)
    private String folio;

    // ==========================================
    // 1. HUÉSPED
    // ==========================================
    @Column(name = "nombre_huesped", nullable = false, length = 150)
    private String nombreHuesped;

    @Column(name = "telefono_huesped", length = 20)
    private String telefonoHuesped;

    @Column(name = "correo_huesped", length = 100)
    private String correoHuesped;

    // ==========================================
    // 2. ESTANCIA
    // ==========================================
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

    // ==========================================
    // 3. HABITACIÓN (Relación)
    // ==========================================
    // Se relaciona directamente con tu tabla de habitaciones existentes
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_habitacion", nullable = false)
    private Habitaciones habitacion;

    // ==========================================
    // 4. PETICIONES & ORIGEN
    // ==========================================
    @Column(name = "notas_peticiones", columnDefinition = "TEXT")
    private String notasPeticiones;

    // ==========================================
    // 5. RESUMEN FINANCIERO
    // ==========================================
    @Column(name = "tarifa_noche", nullable = false)
    private Double tarifaNoche;

    @Column(name = "cargos_extra")
    private Double cargosExtra = 0.0;

    @Column(name = "total", nullable = false)
    private Double total;

    @Column(name = "pendiente", nullable = false)
    private Double pendiente;

    // Estatus financiero: "Pendiente", "Parcial", "Pagado"
    @Column(name = "estatus_pago", nullable = false, length = 20)
    private String estatusPago;

    // ==========================================
    // RELACIÓN CON PAGOS / ANTICIPOS
    // ==========================================
    @OneToMany(mappedBy = "reservacion", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Pago> pagos = new ArrayList<>();

    // Método de conveniencia para asociar pagos fácilmente
    public void agregarPago(Pago pago) {
        pagos.add(pago);
        pago.setReservacion(this);
    }
}