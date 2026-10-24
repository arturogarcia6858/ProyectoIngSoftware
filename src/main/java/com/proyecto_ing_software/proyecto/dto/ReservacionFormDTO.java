package com.proyecto_ing_software.proyecto.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReservacionFormDTO {
    // Datos de Reservación
    private String folio;
    private LocalDateTime fechaCreacion; // Opcional en el DTO
    private Integer idHotel;
    private String nombreHuesped;
    private String telefonoHuesped;
    private String correoHuesped;
    private LocalDate fechaLlegada;
    private LocalDate fechaSalida;
    private Integer noches;
    private Integer adultos;
    private Integer ninos;
    private Integer habitacion;
    private Integer idTipoHabitacion;
    private String numeroHabitacion;
    private String notasPeticiones;

    // Resumen Financiero
    private Double tarifaNoche;
    private Double cargosExtra;
    private Double total;
    private Double pendiente;
    private String estatusPago;

    // Datos de Pago
    private Double monto;
    private String metodoPago;

    // Datos de PagoEfectivo
    private Double montoRecibido;
    private Double cambio;

    // Datos de PagoTarjeta
    private String terminacionTarjeta;
    private String tipoTarjeta;
    private String codigoAutorizacion;

    // Datos de PagoTransferencia
    private String bancoOrigen;
    private String claveRastreo;
}