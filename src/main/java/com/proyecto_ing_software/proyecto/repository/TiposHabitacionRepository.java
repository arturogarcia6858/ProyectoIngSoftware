package com.proyecto_ing_software.proyecto.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.proyecto_ing_software.proyecto.models.Tipos_Habitacion;

@Repository
public interface TiposHabitacionRepository extends JpaRepository<Tipos_Habitacion, Integer> {

    List<Tipos_Habitacion> findByCapacidad(Integer capacidad);
    @Query("SELECT AVG(t.precioBase) FROM Tipos_Habitacion t")
    Double obtenerPrecioPromedio();


    //¿Qué tipos de habitación cuestan menos de cierta cantidad por noche
    List<Tipos_Habitacion> findByPrecioBaseLessThanEqual(Double precioMax);
    //¿Cuál es la habitación más barata?
    List<Tipos_Habitacion> findFirstByOrderByPrecioBaseAsc();
    //¿Cuál es la habitación más cara?
    List<Tipos_Habitacion> findFirstByOrderByPrecioBaseDesc();
    //¿Qué tipo de habitación tiene un precio base superior a $2500?
    List<Tipos_Habitacion> findByPrecioBaseGreaterThan(Double precio);
    //¿Qué tipos de habitación con capacidad para 4 personas están en un rango de precio económico?
    List<Tipos_Habitacion> findByCapacidadAndPrecioBaseLessThanEqual(Integer capacidad, Double precioMax);
}