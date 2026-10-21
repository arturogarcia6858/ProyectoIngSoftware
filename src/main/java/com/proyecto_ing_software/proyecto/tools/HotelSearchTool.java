package com.proyecto_ing_software.proyecto.tools;

import java.util.List;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import com.proyecto_ing_software.proyecto.dto.HabitacionesInfo;
import com.proyecto_ing_software.proyecto.dto.HotelInfo;
import com.proyecto_ing_software.proyecto.services.HotelAssistantService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class HotelSearchTool {

    private final HotelAssistantService assistantService;

    @Tool(description = "Buscar información de hoteles por su nombre, ciudad, o listar el catálogo general de hoteles activos. " +
            "Usar cuando el usuario pregunte por información general de hoteles o pida ver los hoteles disponibles.")
    public List<HotelInfo> searchHotels(
            @ToolParam(description = "Nombre del hotel, ciudad a buscar, o término general (ej. 'todos') si el usuario pide un listado global.", required = false) 
            String query
    ) {
        log.info("Tool invocada - searchHotels con query: {}", query);
        return assistantService.buscarHoteles(query);
    }

    @Tool(description = "Obtener las habitaciones registradas en los hoteles activos. " +
            "Usa esta herramienta tanto para consultar habitaciones disponibles como para inventarios o catálogos completos por hotel y tipo.")
    public List<HabitacionesInfo> searchHabitacionesByHotel(
            @ToolParam(description = "Nombre del hotel a filtrar. Enviar 'todas' si la consulta es general para toda la cadena o no especifica un hotel.", required = false) 
            String nombreHotel
    ) {
        log.info("Tool invocada - searchHabitacionesByHotel con parámetro: {}", nombreHotel);
        return assistantService.buscarHabitacionesPorHotel(nombreHotel);
    }

    @Tool(description = "Buscar habitaciones filtradas por un rango de precios (precio mínimo y precio máximo). " +
            "Usar cuando el usuario pregunte por habitaciones que cuesten entre cierto rango, o busque por presupuesto.")
    public List<com.proyecto_ing_software.proyecto.dto.HabitacionPrecioInfo> searchHabitacionesByPrecioRange(
            @ToolParam(description = "Precio mínimo del rango deseado. Si no se especifica, enviar null o 0.", required = false) 
            Double precioMin,
            @ToolParam(description = "Precio máximo del rango deseado. Si no se especifica, enviar null.", required = false) 
            Double precioMax
    ) {
        log.info("Tool invocada - searchHabitacionesByPrecioRange con min: {} y max: {}", precioMin, precioMax);
        return assistantService.buscarHabitacionesPorRangoPrecio(precioMin, precioMax);
    }

    @Tool(description = "Obtener las características, capacidad, descripción y precios base de los tipos de habitación disponibles en los hoteles. " +
            "Usar cuando el usuario pregunte por las características de los tipos de habitación.")
    public List<com.proyecto_ing_software.proyecto.dto.TipoHabitacionInfo> searchTiposHabitacion() {
        log.info("Tool invocada - searchTiposHabitacion");
        return assistantService.buscarTiposHabitacion();
    }

    @Tool(description = "Buscar habitaciones en un piso específico filtrando por el nombre del hotel o la ciudad donde se ubica (ej. 'Ciudad de México', 'Cancún', 'City Plaza'). " +
            "Devuelve todas las habitaciones de ese piso con su respectivo estado (Disponible, Ocupada, Mantenimiento).")
    public List<HabitacionesInfo> searchHabitacionesByPisoAndHotel(
            @ToolParam(description = "Nombre, sucursal o ciudad del hotel mencionado por el usuario.", required = false) 
            String criterioHotel,
            @ToolParam(description = "Número de piso indicado (ej. 1, 2, 3).", required = false) 
            Integer piso
    ) {
        log.info("Tool invocada - searchHabitacionesByPisoAndHotel con criterio: {} y piso: {}", criterioHotel, piso);
        return assistantService.buscarHabitacionesPorPisoYHotel(criterioHotel, piso);
    }
}