package com.proyecto_ing_software.proyecto.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.proyecto_ing_software.proyecto.models.Hoteles;

@Repository 
public interface HotelesRepository extends JpaRepository<Hoteles, Integer>{
    //¿Qué hoteles en una ciudad específiica tienen habitaciones disponibles para 4 personas?
    List<Hoteles> findDistinctByCiudadIgnoreCaseAndHabitacionesEstadoAndHabitacionesTipoHabitacionCapacidadGreaterThanEqual(String ciudad, String estado, Integer capacidad);
    //¿Qué hoteles activos cuentan con habitaciones tipo Suite a un precio menor a cierta cantidad?
    List<Hoteles> findDistinctByActivoTrueAndHabitacionesTipoHabitacionNombreContainingIgnoreCaseAndHabitacionesTipoHabitacionPrecioBaseLessThanEqual(
    String nombreTipo, Double precioMax
);
    //¿Qué hoteles en una ciudad tienen actualmente habitaciones fuera de servcio o en mantenimiento?
    List<Hoteles> findDistinctByCiudadIgnoreCaseAndHabitacionesEstado(
    String ciudad, String estado
);  
    //¿Qué hoteles tienen habitaciones disponbles en los pisos superiores (por ejemplo 4 o superior)?
    List<Hoteles> findDistinctByHabitacionesPisoGreaterThanEqualAndHabitacionesEstado(
    Integer pisoMin, String estado
);
    //¿Existe algpun hotel activo en una ciudad que tenga habitaciones disponiibles dentro de un rango de precio?
    Boolean existsByActivoTrueAndCiudadIgnoreCaseAndHabitacionesEstadoAndHabitacionesTipoHabitacionPrecioBaseBetween(
    String ciudad, String estado, Double precioMin, Double precioMax
);

    //¿Qué hoteles de un determinado nombre o cadena disponen de habitaciiones sencillas (capacidad = 1) disponibles?
    List<Hoteles> findDistinctByNameContainingIgnoreCaseAndHabitacionesEstadoAndHabitacionesTipoHabitacionCapacidad(
    String nombreHotel, String estado, Integer capacidad
);
}
