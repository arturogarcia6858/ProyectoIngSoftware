package com.proyecto_ing_software.proyecto.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.proyecto_ing_software.proyecto.models.Hoteles;

@Repository 
public interface HotelesRepository extends JpaRepository<Hoteles, Integer>{
    
}
