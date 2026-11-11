package com.proyecto_ing_software.proyecto.Controllador;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Si lo pones en una clase nueva, asegúrate de que tenga @RestController
@RestController
@RequestMapping("/api/cotizador")
public class CotizacionRestController {

    @Autowired
    private com.proyecto_ing_software.proyecto.services.CotizadorService cotizadorService;

    @GetMapping("/calcular")
    public Map<String, Object> calcularCotizacionDinamica(
            @RequestParam("llegada") String llegada,
            @RequestParam("salida") String salida,
            @RequestParam("idTipo") Integer idTipo,
            @RequestParam("precioBase") Double precioBase) {

        LocalDate fechaLlegada = LocalDate.parse(llegada);
        LocalDate fechaSalida = LocalDate.parse(salida);

        double totalDinamico = cotizadorService.calcularTotalEstancia(fechaLlegada, fechaSalida, idTipo, precioBase);

        // Calcular el precio estático (sin reglas) para compararlo
        int noches = (int) java.time.temporal.ChronoUnit.DAYS.between(fechaLlegada, fechaSalida);
        double totalBase = noches * precioBase;

        Map<String, Object> respuesta = new HashMap<>();
        respuesta.put("total", totalDinamico);
        respuesta.put("esTarifaEspecial", totalDinamico != totalBase);
        return respuesta;
    }
}