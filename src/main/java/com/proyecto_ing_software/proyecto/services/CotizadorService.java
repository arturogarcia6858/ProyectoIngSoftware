package com.proyecto_ing_software.proyecto.services;

import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.proyecto_ing_software.proyecto.models.TarifaTemporada;
import com.proyecto_ing_software.proyecto.repository.TarifaTemporadaRepository;

@Service
public class CotizadorService {

    @Autowired
    private TarifaTemporadaRepository tarifaTemporadaRepository;

    /**
     * Calcula el costo total de una estancia evaluando noche por noche de manera
     * optimizada en memoria.
     */
    public double calcularTotalEstancia(LocalDate fechaLlegada, LocalDate fechaSalida, Integer idTipoHabitacion,
            Double precioBase) {

        // 1. Una sola consulta SQL: Traer todas las tarifas estacionales que cruzan con
        // esta reserva
        List<TarifaTemporada> temporadas = tarifaTemporadaRepository.findTemporadasPorRangoYTipo(fechaLlegada,
                fechaSalida, idTipoHabitacion);

        double totalEstancia = 0.0;
        LocalDate diaActual = fechaLlegada;

        // 2. Iterar la estancia día por día en memoria (sin tocar la BD)
        while (diaActual.isBefore(fechaSalida)) {
            Double tarifaEspecial = null;

            // Buscar si el día actual cae dentro de alguna de las temporadas obtenidas
            for (TarifaTemporada t : temporadas) {
                if (!diaActual.isBefore(t.getFechaInicio()) && !diaActual.isAfter(t.getFechaFin())) {
                    tarifaEspecial = t.getPrecioNoche();
                    break;
                }
            }

            if (tarifaEspecial != null) {
                totalEstancia += tarifaEspecial;
            } else {
                totalEstancia += precioBase;
            }

            diaActual = diaActual.plusDays(1);
        }

        return totalEstancia;
    }
}