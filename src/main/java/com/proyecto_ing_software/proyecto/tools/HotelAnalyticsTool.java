package com.proyecto_ing_software.proyecto.tools;

import java.time.Year;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto_ing_software.proyecto.models.Habitaciones;
import com.proyecto_ing_software.proyecto.models.Hoteles;
import com.proyecto_ing_software.proyecto.models.Reservacion;
import com.proyecto_ing_software.proyecto.models.Tipos_Habitacion;
import com.proyecto_ing_software.proyecto.repository.HabitacionesRepository;
import com.proyecto_ing_software.proyecto.repository.HotelesRepository;
import com.proyecto_ing_software.proyecto.repository.ReservacionRepository;
import com.proyecto_ing_software.proyecto.repository.TiposHabitacionRepository;

@Component
public class HotelAnalyticsTool {

        private final ReservacionRepository reservacionRepository;
        private final HabitacionesRepository habitacionesRepository;
        private final HotelesRepository hotelesRepository;
        private final TiposHabitacionRepository tiposRepository;

        public HotelAnalyticsTool(
                        ReservacionRepository reservacionRepository,
                        HabitacionesRepository habitacionesRepository,
                        HotelesRepository hotelesRepository,
                        TiposHabitacionRepository tiposRepository) {
                this.reservacionRepository = reservacionRepository;
                this.habitacionesRepository = habitacionesRepository;
                this.hotelesRepository = hotelesRepository;
                this.tiposRepository = tiposRepository;
        }

        @Transactional(readOnly = true)
        @Tool(description = "Obtiene el reporte financiero y de KPIs hoteleros (Ingresos, ADR, RevPAR, Ocupación, Tasa de Cancelación, desglose mensual, rendimiento por sucursal y por categoría de habitación) de un año específico (2021 a 2026) o comparativo multianual. Úsala cuando el GERENTE pregunte por estadísticas, ventas, ingresos, ocupación o recomendaciones de negocio.")
        public String consultarMetricasGerencialesPorAnio(
                        @ToolParam(description = "Año a consultar (ej. 2021, 2022, 2023, 2024, 2025, 2026). Si no especifica año, envía 2026.", required = false) Integer anio) {
                int anioConsulta = (anio != null && anio >= 2020 && anio <= 2030) ? anio : 2026;
                List<Reservacion> todas = reservacionRepository.findAllConDetalles();
                List<Habitaciones> habitacionesActivas = habitacionesRepository.findAllActiveHotelsHabitaciones();
                long numCuartos = Math.max(1, habitacionesActivas.size());
                long cuartosNocheDisponibles = numCuartos * Year.of(anioConsulta).length();

                List<Reservacion> delAnio = todas.stream()
                                .filter(r -> r.getFechaLlegada() != null
                                                && r.getFechaLlegada().getYear() == anioConsulta)
                                .toList();

                List<Reservacion> efectivas = delAnio.stream()
                                .filter(r -> r.getEstatusEstancia() == null
                                                || !r.getEstatusEstancia().equalsIgnoreCase("Cancelada"))
                                .toList();

                long canceladas = delAnio.size() - efectivas.size();
                double ingresos = efectivas.stream().mapToDouble(r -> r.getTotal() != null ? r.getTotal() : 0.0).sum();
                long noches = efectivas.stream().mapToLong(r -> r.getNoches() != null ? r.getNoches() : 1).sum();

                double adr = noches > 0 ? ingresos / noches : 0.0;
                double ocupacion = Math.min(100.0, ((double) noches / cuartosNocheDisponibles) * 100.0);
                double revPar = ingresos / cuartosNocheDisponibles;
                double tasaCancelacion = !delAnio.isEmpty() ? ((double) canceladas / delAnio.size()) * 100.0 : 0.0;

                StringBuilder sb = new StringBuilder();
                sb.append("=== REPORTE EJECUTIVO DEL AÑO ").append(anioConsulta).append(" ===\n");
                sb.append(String.format("- Ingresos Efectivos Totales: $%,.2f MXN\n", ingresos));
                sb.append(String.format("- Reservaciones Efectivas: %d | Canceladas: %d (Tasa Cancelación: %.1f%%)\n",
                                efectivas.size(), canceladas, tasaCancelacion));
                sb.append(String.format("- Noches Vendidas: %d noches\n", noches));
                sb.append(String.format("- ADR (Tarifa Promedio Diaria): $%,.2f MXN\n", adr));
                sb.append(String.format("- %% Ocupación Anual: %.1f%% | RevPAR: $%,.2f MXN\n\n", ocupacion, revPar));

                String[] meses = { "Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic" };
                sb.append("DESGLOSE MENSUAL (").append(anioConsulta).append("):\n");
                for (int m = 1; m <= 12; m++) {
                        final int mesIdx = m;
                        double ingMes = efectivas.stream()
                                        .filter(r -> r.getFechaLlegada().getMonthValue() == mesIdx)
                                        .mapToDouble(r -> r.getTotal() != null ? r.getTotal() : 0.0)
                                        .sum();
                        long resMes = efectivas.stream()
                                        .filter(r -> r.getFechaLlegada().getMonthValue() == mesIdx)
                                        .count();
                        sb.append(String.format("  * %s: $%,.2f MXN (%d reservas)\n", meses[m - 1], ingMes, resMes));
                }

                sb.append("\nINGRESOS POR SUCURSAL (").append(anioConsulta).append("):\n");
                for (Hoteles h : hotelesRepository.findByActivo(true)) {
                        double ingHotel = efectivas.stream()
                                        .filter(r -> r.getHotel() != null && r.getHotel().getId().equals(h.getId()))
                                        .mapToDouble(r -> r.getTotal() != null ? r.getTotal() : 0.0)
                                        .sum();
                        sb.append(String.format("  * %s (%s): $%,.2f MXN\n", h.getName(), h.getCiudad(), ingHotel));
                }

                sb.append("\nRENDIMIENTO POR CATEGORÍA DE HABITACIÓN (").append(anioConsulta).append("):\n");
                for (Tipos_Habitacion t : tiposRepository.findAll()) {
                        double ingCat = efectivas.stream()
                                        .filter(r -> r.getHabitacion() != null
                                                        && r.getHabitacion().getTipoHabitacion() != null
                                                        && r.getHabitacion().getTipoHabitacion().getId_tipo()
                                                                        .equals(t.getId_tipo()))
                                        .mapToDouble(r -> r.getTotal() != null ? r.getTotal() : 0.0)
                                        .sum();
                        sb.append(String.format("  * %s (Tarifa Base Actual: $%,.2f): Ingresos de $%,.2f MXN\n",
                                        t.getNombre(), t.getPrecioBase(), ingCat));
                }

                return sb.toString();
        }

        @Transactional(readOnly = true)
        @Tool(description = "Obtiene el comparativo histórico de ingresos y reservaciones de todos los años registrados (incluyendo años futuros como 2027+) y el Top 10 de Clientes Frecuentes VIP con mayor gasto acumulado.")
        public String consultarResumenMultianualYClientesVip() {
                List<Reservacion> todas = reservacionRepository.findAllConDetalles();
                List<Reservacion> efectivas = todas.stream()
                                .filter(r -> r.getEstatusEstancia() == null
                                                || !r.getEstatusEstancia().equalsIgnoreCase("Cancelada"))
                                .toList();

                int anioMax = efectivas.stream()
                                .filter(r -> r.getFechaLlegada() != null)
                                .mapToInt(r -> r.getFechaLlegada().getYear())
                                .max()
                                .orElse(Year.now().getValue());
                anioMax = Math.max(anioMax, Year.now().getValue());

                StringBuilder sb = new StringBuilder(
                                "=== COMPARATIVO HISTÓRICO MULTIANUAL (2021-" + anioMax + ") ===\n");
                for (int a = 2021; a <= anioMax; a++) {
                        final int anio = a;
                        List<Reservacion> resAnio = efectivas.stream()
                                        .filter(r -> r.getFechaLlegada() != null
                                                        && r.getFechaLlegada().getYear() == anio)
                                        .toList();
                        double ing = resAnio.stream().mapToDouble(r -> r.getTotal() != null ? r.getTotal() : 0.0).sum();
                        long noches = resAnio.stream().mapToLong(r -> r.getNoches() != null ? r.getNoches() : 1).sum();
                        sb.append(String.format("- Año %d: $%,.2f MXN | %d reservas efectivas | %d noches vendidas\n",
                                        anio, ing, resAnio.size(), noches));
                }

                Map<String, List<Reservacion>> porCorreo = new HashMap<>();
                for (Reservacion r : efectivas) {
                        if (r.getCorreoHuesped() != null && !r.getCorreoHuesped().isBlank()) {
                                porCorreo.computeIfAbsent(r.getCorreoHuesped().trim().toLowerCase(),
                                                k -> new ArrayList<>()).add(r);
                        }
                }

                record VipTmp(String nombre, String correo, int estancias, double gasto) {
                }
                List<VipTmp> topVip = porCorreo.values().stream()
                                .map(lista -> new VipTmp(
                                                lista.get(0).getNombreHuesped(),
                                                lista.get(0).getCorreoHuesped(),
                                                lista.size(),
                                                lista.stream().mapToDouble(
                                                                r -> r.getTotal() != null ? r.getTotal() : 0.0).sum()))
                                .sorted(Comparator.comparingDouble(VipTmp::gasto).reversed())
                                .limit(10)
                                .toList();

                sb.append("\n=== TOP 10 CLIENTES FRECUENTES VIP (HISTÓRICO) ===\n");
                for (int i = 0; i < topVip.size(); i++) {
                        VipTmp v = topVip.get(i);
                        sb.append(String.format("%d. %s (%s) - %d estancias - Gasto Acumulado: $%,.2f MXN\n",
                                        i + 1, v.nombre(), v.correo(), v.estancias(), v.gasto()));
                }

                return sb.toString();
        }
}