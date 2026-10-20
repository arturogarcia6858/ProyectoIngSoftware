package com.proyecto_ing_software.proyecto.services;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto_ing_software.proyecto.dto.HabitacionesInfo;
import com.proyecto_ing_software.proyecto.dto.HotelInfo;
import com.proyecto_ing_software.proyecto.repository.HabitacionesRepository;
import com.proyecto_ing_software.proyecto.repository.HotelesRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class HotelAssistantService {

    private final HotelesRepository hotelesRepository;
    private final HabitacionesRepository habitacionesRepository;

    @Transactional(readOnly = true)
    public List<HotelInfo> buscarHoteles(String query) {
        log.info("Servicio - Buscando hoteles con criterio: {}", query);
        // Aquí puedes usar métodos de tu repositorio para buscar por nombre o ciudad
        return hotelesRepository.findAll().stream()
                .filter(h -> h.getName().toLowerCase().contains(query.toLowerCase()) || 
                             h.getCiudad().toLowerCase().contains(query.toLowerCase()))
                .map(h -> new HotelInfo(
                        h.getName(),
                        h.getDireccion(),
                        h.getCiudad(),
                        h.getTelefono(),
                        h.getEmail(),
                        String.valueOf(h.getActivo())
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<HabitacionesInfo> buscarHabitacionesPorHotel(String nombreHotel) {
        log.info("Servicio - Buscando habitaciones para el hotel/criterio: {}", nombreHotel);

        return habitacionesRepository.findAll().stream()
                // FILTRO DE SEGURIDAD OBLIGATORIO: Ignorar habitaciones si el hotel asociado es nulo o está inactivo
                .filter(hab -> hab.getHotel() != null && hab.getHotel().getActivo()) 
                .filter(hab -> {
                    if (nombreHotel == null || nombreHotel.isBlank() || "todas".equalsIgnoreCase(nombreHotel.trim())) {
                        return true; // Si pide todas, traemos todas las de hoteles activos
                    }
                    // Si especifica un nombre, filtramos por ese hotel
                    return hab.getHotel().getName() != null &&
                        hab.getHotel().getName().toLowerCase().contains(nombreHotel.toLowerCase());
                })
                .map(hab -> new HabitacionesInfo(
                        hab.getNumero(),
                        String.valueOf(hab.getPiso()),
                        hab.getEstado(),
                        hab.getHotel().getName(),
                        hab.getTipoHabitacion() != null ? hab.getTipoHabitacion().getNombre() : "General"
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<com.proyecto_ing_software.proyecto.dto.HabitacionPrecioInfo> buscarHabitacionesPorRangoPrecio(Double precioMin, Double precioMax) {
        log.info("Servicio - Buscando habitaciones por rango de precio: {} a {}", precioMin, precioMax);

        return habitacionesRepository.findAll().stream()
                // Regla de seguridad: Solo hoteles activos y que tengan tipo de habitación asignado
                .filter(hab -> hab.getHotel() != null && hab.getHotel().getActivo())
                .filter(hab -> hab.getTipoHabitacion() != null)
                .filter(hab -> {
                    Double precio = hab.getTipoHabitacion().getPrecioBase();
                    if (precio == null) return false;
                    
                    // Validar contra el rango proporcionado (si vienen nulos, se asume sin límite o por defecto)
                    boolean cumpleMin = (precioMin == null || precio >= precioMin);
                    boolean cumpleMax = (precioMax == null || precio <= precioMax);
                    return cumpleMin && cumpleMax;
                })
                .map(hab -> new com.proyecto_ing_software.proyecto.dto.HabitacionPrecioInfo(
                        hab.getHotel().getName(),
                        hab.getNumero(),
                        hab.getTipoHabitacion().getNombre(),
                        hab.getTipoHabitacion().getCapacidad() != null ? hab.getTipoHabitacion().getCapacidad() + " pers." : "N/A",
                        hab.getTipoHabitacion().getPrecioBase()
                ))
                .toList();
    }
}