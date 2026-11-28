package com.proyecto_ing_software.proyecto.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.proyecto_ing_software.proyecto.models.Reservacion;

@Repository
public interface ReservacionRepository extends JpaRepository<Reservacion, Integer> {
        Reservacion findByFolio(String folio);

        List<Reservacion> findByUsuario_IdUsuario(Long idUsuario);

        List<Reservacion> findByUsuarioEmail(String email);

        @Query("SELECT r FROM Reservacion r JOIN FETCH r.hotel JOIN FETCH r.habitacion hab JOIN FETCH hab.tipoHabitacion ORDER BY r.fechaLlegada DESC")
        List<Reservacion> findAllConDetalles();

        // Check-ins pendientes para hoy (o rezagados) que siguen en estado Confirmada
        @Query("SELECT r FROM Reservacion r JOIN FETCH r.hotel JOIN FETCH r.habitacion hab JOIN FETCH hab.tipoHabitacion "
                        +
                        "WHERE r.fechaLlegada <= :hoy AND (r.estatusEstancia IS NULL OR r.estatusEstancia = 'Confirmada') "
                        +
                        "ORDER BY r.fechaLlegada ASC")
        List<Reservacion> findCheckInsPendientes(@Param("hoy") LocalDate hoy);

        // Huéspedes actualmente en el hotel (listos para Check-out hoy o activos)
        @Query("SELECT r FROM Reservacion r JOIN FETCH r.hotel JOIN FETCH r.habitacion hab JOIN FETCH hab.tipoHabitacion "
                        +
                        "WHERE r.estatusEstancia = 'Hospedado' " +
                        "ORDER BY r.fechaSalida ASC")
        List<Reservacion> findHuespedesHospedados();

        @Query(value = "SELECT r FROM Reservacion r " +
                        "LEFT JOIN FETCH r.hotel h " +
                        "LEFT JOIN FETCH r.habitacion hab " +
                        "LEFT JOIN FETCH hab.tipoHabitacion " +
                        "WHERE (:q IS NULL OR :q = '' OR " +
                        "LOWER(r.folio) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
                        "LOWER(r.nombreHuesped) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
                        "LOWER(h.name) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
                        "LOWER(hab.numero) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
                        "LOWER(r.estatusEstancia) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
                        "LOWER(r.estatusPago) LIKE LOWER(CONCAT('%', :q, '%'))) " +
                        "ORDER BY r.fechaLlegada DESC", countQuery = "SELECT COUNT(r) FROM Reservacion r " +
                                        "LEFT JOIN r.hotel h " +
                                        "LEFT JOIN r.habitacion hab " +
                                        "WHERE (:q IS NULL OR :q = '' OR " +
                                        "LOWER(r.folio) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
                                        "LOWER(r.nombreHuesped) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
                                        "LOWER(h.name) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
                                        "LOWER(hab.numero) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
                                        "LOWER(r.estatusEstancia) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
                                        "LOWER(r.estatusPago) LIKE LOWER(CONCAT('%', :q, '%')))")
        Page<Reservacion> buscarPaginadas(@Param("q") String q, Pageable pageable);

        @Query(value = "SELECT r FROM Reservacion r " +
                        "LEFT JOIN FETCH r.hotel h " +
                        "LEFT JOIN FETCH r.habitacion hab " +
                        "LEFT JOIN FETCH hab.tipoHabitacion " +
                        "WHERE r.usuario.email = :email AND (:q IS NULL OR :q = '' OR " +
                        "LOWER(r.folio) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
                        "LOWER(h.name) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
                        "LOWER(hab.numero) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
                        "LOWER(r.estatusEstancia) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
                        "LOWER(r.estatusPago) LIKE LOWER(CONCAT('%', :q, '%'))) " +
                        "ORDER BY r.fechaLlegada DESC", countQuery = "SELECT COUNT(r) FROM Reservacion r " +
                                        "LEFT JOIN r.hotel h " +
                                        "LEFT JOIN r.habitacion hab " +
                                        "WHERE r.usuario.email = :email AND (:q IS NULL OR :q = '' OR " +
                                        "LOWER(r.folio) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
                                        "LOWER(h.name) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
                                        "LOWER(hab.numero) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
                                        "LOWER(r.estatusEstancia) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
                                        "LOWER(r.estatusPago) LIKE LOWER(CONCAT('%', :q, '%')))")
        Page<Reservacion> buscarPaginadasPorCliente(@Param("email") String email, @Param("q") String q,
                        Pageable pageable);
}