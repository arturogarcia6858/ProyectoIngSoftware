package com.proyecto_ing_software.proyecto.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.proyecto_ing_software.proyecto.models.Habitaciones;

@Repository
public interface HabitacionesRepository extends JpaRepository<Habitaciones, Integer> {

        List<Habitaciones> findByHotelIdAndEstado(Integer idHotel, String estado);

        Long countByHotelId(Integer idHotel);

        Long countByEstado(String estado);

        // ¿Hay habitaciones disponibles en un hotel en un piso en particular?
        List<Habitaciones> findByHotelIdAndPisoAndEstado(Integer idHotel, Integer piso, String estado);

        // ¿Qué habitaciones en un hotel NO se encuentran disponibles actualmente?
        List<Habitaciones> findByHotelIdAndEstadoNot(Integer idHotel, String estado);

        // ¿Existen habitaciones en los pisos superiores al piso N?
        List<Habitaciones> findByPisoGreaterThanEqualAndEstado(Integer piso, String estado);

        // ¿Qué habitaciones están disponibles en la planta baja?
        List<Habitaciones> findByPisoAndEstado(Integer piso, String estado);

        // ¿Qué habitaciones de un hotel están disponiibles en un rango de pisos?
        List<Habitaciones> findByHotelIdAndPisoBetweenAndEstado(Integer idHotel, Integer pisoMin, Integer pisoMax,
                        String estado);

        // ¿Que habitaciones disponibles en un hotel cuestan menos de cierta cantidad?
        List<Habitaciones> findByHotelIdAndEstadoAndTipoHabitacionPrecioBaseLessThanEqual(Integer idHotel,
                        String estado,
                        Double precio);

        // ¿Existen habitaciones familiares (capacidad >= 4) disponibles en un hotel
        // específico?
        List<Habitaciones> findByHotelIdAndEstadoAndTipoHabitacionCapacidadGreaterThanEqual(Integer idHotel,
                        String estado,
                        Integer capacidad);

        // Quiero ver las opciones disponibles en Cancún para 2 personas con su precio y
        // hotel
        List<Habitaciones> findByHotelCiudadIgnoreCaseAndTipoHabitacionCapacidadAndEstado(String ciudad,
                        Integer capacidad,
                        String estado);

        // Muestra las habitaciones Suite en hoteles activos que no superen los $2,000
        // por noche
        List<Habitaciones> findByTipoHabitacionNombreContainingIgnoreCaseAndHotelActivoTrueAndTipoHabitacionPrecioBaseLessThanEqual(
                        String tipoNombre, Double precioMax);

        // ¿Qué habitaciones para familias (4+ personas) están disponibles en pisos
        // bajos (piso 1 o 2)?
        List<Habitaciones> findByTipoHabitacionCapacidadGreaterThanEqualAndPisoLessThanEqualAndEstado(
                        Integer capacidadMin,
                        Integer pisoMax, String estado);

        // ¿Cuáles son las habitaciones de un hotel específico ordenadas de la más
        // barata a la más cara?
        List<Habitaciones> findByHotelIdOrderByTipoHabitacionPrecioBaseAsc(Integer idHotel);

        // ¿Qué habitaciones están en mantenimiento en hoteles de una ciudad específica?
        List<Habitaciones> findByHotelCiudadIgnoreCaseAndEstado(String ciudad, String estado);

        // ¿Existe alguna habitación disponible con precio mayor a $3,000 en todo el
        // sistema?
        Long countByEstadoAndTipoHabitacionPrecioBaseGreaterThan(String estado, Double precio);

        // ¿Cuántas habitaciones disponibles de tipo 'Doble' tiene un hotel en
        // específico?
        Long countByHotelIdAndTipoHabitacionNombreIgnoreCaseAndEstado(Integer idHotel, String nombreTipo,
                        String estado);

        // Muestra todas las habitaciones cuyo precio esté entre $1,200 y $2,500 en un
        // hotel específico
        List<Habitaciones> findByHotelIdAndTipoHabitacionPrecioBaseBetween(Integer idHotel, Double precioMin,
                        Double precioMax);

        // ¿Cuál es la habitación disponible con mayor capacidad en una ciudad
        // determinada?
        List<Habitaciones> findByHotelCiudadIgnoreCaseAndEstadoOrderByTipoHabitacionCapacidadDesc(String ciudad,
                        String estado);

        // ¿Qué habitaciones/hoteles en una ciudad tienen disponibilidad para N
        // personas?
        List<Habitaciones> findByHotelCiudadIgnoreCaseAndEstadoAndTipoHabitacionCapacidadGreaterThanEqual(String ciudad,
                        String estado, Integer capacidad);

        // ¿Qué habitaciones tipo Suite en hoteles activos no superan cierto precio?
        // (Nota: el atributo en tu entidad Hoteles es 'name', así que la navegación es
        // hotel.activo)
        List<Habitaciones> findByHotelActivoTrueAndTipoHabitacionNombreContainingIgnoreCaseAndTipoHabitacionPrecioBaseLessThanEqual(
                        String nombreTipo, Double precioMax);

        // ¿Existe opción activa por ciudad y rango de precio
        List<Habitaciones> findByHotelActivoTrueAndHotelCiudadIgnoreCaseAndEstadoAndTipoHabitacionPrecioBaseBetween(
                        String ciudad, String estado, Double precioMin, Double precioMax);

        // ¿Qué habitaciones de una cadena/hotel por nombre tienen disponibilidad
        // individual?
        List<Habitaciones> findByHotelNameContainingIgnoreCaseAndEstadoAndTipoHabitacionCapacidad(String nombreHotel,
                        String estado, Integer capacidad);

        @Query("SELECT h FROM Habitaciones h JOIN h.hotel hot JOIN h.tipoHabitacion t WHERE h.estado = 'Disponible' AND hot.activo = true")
        List<Habitaciones> findHabitacionesDisponibles();

        @Query("SELECT h FROM Habitaciones h JOIN h.hotel hot JOIN h.tipoHabitacion t ORDER BY hot.name ASC, h.numero ASC")
        List<Habitaciones> findAllHabitacionesConDetalles();

        @Query("SELECT h FROM Habitaciones h JOIN h.tipoHabitacion t WHERE t.precioBase BETWEEN :min AND :max ORDER BY t.precioBase ASC")
        List<Habitaciones> findByPrecioRango(@Param("min") Double min, @Param("max") Double max);

        List<Habitaciones> findByEstado(String estado);

        @Query("SELECT h FROM Habitaciones h JOIN h.hotel hot WHERE hot.activo = true")
        List<Habitaciones> findAllActiveHotelsHabitaciones();

        @Query("SELECT COUNT(h) > 0 FROM Habitaciones h WHERE h.tipoHabitacion.id_tipo = :idTipo")
        boolean existsByTipoHabitacionEspecifico(@Param("idTipo") Integer idTipo);

        @Query("SELECT COUNT(h) > 0 FROM Habitaciones h WHERE h.hotel.id = :idHotel")
        boolean existsByHotelIdEspecifico(@Param("idHotel") Integer idHotel);

        List<Habitaciones> findByHotelId(Integer idHotel);

        @Query("SELECT h FROM Habitaciones h JOIN FETCH h.hotel hot JOIN FETCH h.tipoHabitacion t " +
                        "WHERE hot.activo = true " +
                        "AND (:idHotel IS NULL OR hot.id = :idHotel) " +
                        "AND (:capacidad IS NULL OR t.capacidad >= :capacidad) " +
                        "AND h.estado != 'Mantenimiento' " +
                        "AND h.id_habitacion NOT IN (" +
                        "    SELECT r.habitacion.id_habitacion FROM Reservacion r " +
                        "    WHERE (r.estatusEstancia IS NULL OR (r.estatusEstancia != 'Cancelada' AND r.estatusEstancia != 'Finalizada')) "
                        +
                        "    AND r.fechaLlegada < :fechaSalida " +
                        "    AND r.fechaSalida > :fechaLlegada" +
                        ") ORDER BY hot.name ASC, t.precioBase ASC")
        List<Habitaciones> buscarDisponiblesPorFechas(
                        @Param("idHotel") Integer idHotel,
                        @Param("fechaLlegada") java.time.LocalDate fechaLlegada,
                        @Param("fechaSalida") java.time.LocalDate fechaSalida,
                        @Param("capacidad") Integer capacidad);

}