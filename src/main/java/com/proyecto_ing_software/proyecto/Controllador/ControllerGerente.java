package com.proyecto_ing_software.proyecto.Controllador;

import java.time.LocalDate;
import java.time.Year;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.proyecto_ing_software.proyecto.models.ConversacionUsuario;
import com.proyecto_ing_software.proyecto.models.Habitaciones;
import com.proyecto_ing_software.proyecto.models.Hoteles;
import com.proyecto_ing_software.proyecto.models.Reservacion;
import com.proyecto_ing_software.proyecto.models.Tipos_Habitacion;
import com.proyecto_ing_software.proyecto.models.Usuario;
import com.proyecto_ing_software.proyecto.repository.ConversacionUsuarioRepository;
import com.proyecto_ing_software.proyecto.repository.CuponDescuentoRepository;
import com.proyecto_ing_software.proyecto.repository.HabitacionesRepository;
import com.proyecto_ing_software.proyecto.repository.HotelesRepository;
import com.proyecto_ing_software.proyecto.repository.ReservacionRepository;
import com.proyecto_ing_software.proyecto.repository.TarifaTemporadaRepository;
import com.proyecto_ing_software.proyecto.repository.TiposHabitacionRepository;
import com.proyecto_ing_software.proyecto.repository.UsuarioRepository;
import com.proyecto_ing_software.proyecto.services.EmailService;

@Controller
public class ControllerGerente {

        @Autowired
        private ReservacionRepository reservacionRepo;

        @Autowired
        private HabitacionesRepository habitacionesRepo;

        @Autowired
        private HotelesRepository hotelesRepo;

        @Autowired
        private TiposHabitacionRepository tiposRepo;

        @Autowired
        private UsuarioRepository usuarioRepository;

        @Autowired
        private ConversacionUsuarioRepository conversacionUsuarioRepository;

        @Autowired
        private EmailService emailService;

        @Autowired
        private TarifaTemporadaRepository tarifaTemporadaRepo;

        @Autowired
        private CuponDescuentoRepository cuponRepo;

        public record CategoriaMetricaDTO(
                        Integer idTipo,
                        String nombre,
                        Integer capacidad,
                        String descripcion,
                        Double precioBaseActual,
                        long reservasHistoricas,
                        long nochesVendidasAnioActual,
                        double ingresoAnioActual) {
        }

        public record ClienteFrecuenteDTO(
                        String nombreHuesped,
                        String correoHuesped,
                        String telefonoHuesped,
                        long totalEstancias,
                        long totalNoches,
                        double gastoAcumulado,
                        LocalDate ultimaVisita,
                        long diasInactivo) { // NUEVO CAMPO
        }

        public record FilaReporteMensualDTO(
                        int numeroMes,
                        String nombreMes,
                        long reservasEfectivas,
                        long reservasCanceladas,
                        long nochesVendidas,
                        double ingresoHospedaje,
                        double ingresoCargosExtra,
                        double ingresoTotalNeto,
                        double adrMensual,
                        double porcentajeOcupacion) {
        }

        public record FilaReporteAnualDTO(
                        int anio,
                        long reservasEfectivas,
                        long reservasCanceladas,
                        long nochesVendidas,
                        double ingresoHospedaje,
                        double ingresoCargosExtra,
                        double ingresoTotalNeto,
                        double adrAnual,
                        double ticketPromedio) {
        }

        public record AlertaEstrategica(String tipo, String titulo, String detalle, String accionSugerida,
                        String urlDestino) { // NUEVO CAMPO
        }

        private void cargarUsuarioEnModelo(Authentication auth, Model model) {
                if (auth != null && auth.isAuthenticated()) {
                        usuarioRepository.findByEmail(auth.getName())
                                        .ifPresent(u -> model.addAttribute("usuario", u));
                }
        }

        private List<Integer> obtenerAniosDisponiblesDinamicos(List<Reservacion> todasReservas) {
                java.util.Set<Integer> aniosSet = new java.util.TreeSet<>(Comparator.reverseOrder());
                int anioActual = LocalDate.now().getYear();
                for (int a = 2021; a <= anioActual; a++) {
                        aniosSet.add(a);
                }
                if (todasReservas != null) {
                        for (Reservacion r : todasReservas) {
                                if (r.getFechaLlegada() != null) {
                                        aniosSet.add(r.getFechaLlegada().getYear());
                                }
                        }
                }
                return new ArrayList<>(aniosSet);
        }

        @GetMapping("/gerencia")
        public String raizGerencia() {
                return "redirect:/gerencia/dashboard";
        }

        // =========================================================================
        // VISTA 1: DASHBOARD EJECUTIVO Y KPIs HOTELEROS (/gerencia/dashboard)
        // =========================================================================
        @GetMapping("/gerencia/dashboard")
        public String dashboardEjecutivo(
                        @RequestParam(value = "anio", required = false) Integer anio,
                        @RequestParam(value = "idHotel", required = false) Integer idHotel,
                        Model model,
                        Authentication auth) {

                cargarUsuarioEnModelo(auth, model);

                int anioSeleccionado = (anio != null) ? anio : LocalDate.now().getYear();
                int anioAnterior = anioSeleccionado - 1;

                List<Hoteles> hoteles = hotelesRepo.findByActivo(true);
                List<Habitaciones> todasHabitaciones = habitacionesRepo.findAllActiveHotelsHabitaciones();
                List<Reservacion> todasReservas = reservacionRepo.findAllConDetalles();

                // Habitaciones disponibles físicamente según el filtro de sucursal
                long numCuartosDisponibles = todasHabitaciones.stream()
                                .filter(h -> idHotel == null
                                                || (h.getHotel() != null && h.getHotel().getId().equals(idHotel)))
                                .count();
                if (numCuartosDisponibles == 0)
                        numCuartosDisponibles = 1;

                int diasDelAnio = Year.of(anioSeleccionado).length();
                long cuartosNocheDisponiblesAnual = numCuartosDisponibles * diasDelAnio;

                // Filtrar reservaciones del año seleccionado y sucursal
                List<Reservacion> reservasPeriodo = todasReservas.stream()
                                .filter(r -> r.getFechaLlegada() != null
                                                && r.getFechaLlegada().getYear() == anioSeleccionado)
                                .filter(r -> idHotel == null
                                                || (r.getHotel() != null && r.getHotel().getId().equals(idHotel)))
                                .toList();

                // Filtrar reservaciones efectivas (No canceladas)
                List<Reservacion> reservasEfectivas = reservasPeriodo.stream()
                                .filter(r -> r.getEstatusEstancia() == null
                                                || !r.getEstatusEstancia().equalsIgnoreCase("Cancelada"))
                                .toList();

                long totalReservas = reservasPeriodo.size();
                long totalCanceladas = totalReservas - reservasEfectivas.size();

                double ingresosTotales = reservasEfectivas.stream()
                                .mapToDouble(r -> r.getTotal() != null ? r.getTotal() : 0.0)
                                .sum();

                long nochesVendidas = reservasEfectivas.stream()
                                .mapToLong(r -> r.getNoches() != null ? r.getNoches() : 1)
                                .sum();

                // CÁLCULO DE LOS 4 KPIs ESTÁNDAR DE LA INDUSTRIA HOTELERA
                double kpiAdr = (nochesVendidas > 0) ? (ingresosTotales / nochesVendidas) : 0.0;
                double kpiOcupacion = Math.min(100.0, ((double) nochesVendidas / cuartosNocheDisponiblesAnual) * 100.0);
                double kpiRevPar = ingresosTotales / cuartosNocheDisponiblesAnual;
                double kpiTasaCancelacion = (totalReservas > 0) ? (((double) totalCanceladas / totalReservas) * 100.0)
                                : 0.0;

                // NUEVOS KPIs ENRIQUECIDOS: ALOS y Fuga
                double kpiAlos = (reservasEfectivas.size() > 0) ? ((double) nochesVendidas / reservasEfectivas.size())
                                : 0.0;
                double costoFugaCancelaciones = reservasPeriodo.stream()
                                .filter(r -> r.getEstatusEstancia() != null
                                                && r.getEstatusEstancia().equalsIgnoreCase("Cancelada"))
                                .mapToDouble(r -> r.getTotal() != null ? r.getTotal() : 0.0)
                                .sum();

                // DATOS PARA GRÁFICA 1: INGRESOS MENSUALES (AÑO SELECCIONADO VS AÑO ANTERIOR)
                List<Double> ingresosMensualesActual = new ArrayList<>();
                List<Double> ingresosMensualesPrevio = new ArrayList<>();
                List<Integer> reservasPorMesActual = new ArrayList<>();

                for (int mes = 1; mes <= 12; mes++) {
                        final int m = mes;
                        double sumaMesActual = reservasEfectivas.stream()
                                        .filter(r -> r.getFechaLlegada().getMonthValue() == m)
                                        .mapToDouble(r -> r.getTotal() != null ? r.getTotal() : 0.0)
                                        .sum();
                        ingresosMensualesActual.add(Math.round(sumaMesActual * 100.0) / 100.0);

                        int conteoMes = (int) reservasEfectivas.stream()
                                        .filter(r -> r.getFechaLlegada().getMonthValue() == m)
                                        .count();
                        reservasPorMesActual.add(conteoMes);

                        double sumaMesPrevio = todasReservas.stream()
                                        .filter(r -> r.getFechaLlegada() != null
                                                        && r.getFechaLlegada().getYear() == anioAnterior
                                                        && r.getFechaLlegada().getMonthValue() == m)
                                        .filter(r -> idHotel == null || (r.getHotel() != null
                                                        && r.getHotel().getId().equals(idHotel)))
                                        .filter(r -> r.getEstatusEstancia() == null
                                                        || !r.getEstatusEstancia().equalsIgnoreCase("Cancelada"))
                                        .mapToDouble(r -> r.getTotal() != null ? r.getTotal() : 0.0)
                                        .sum();
                        ingresosMensualesPrevio.add(Math.round(sumaMesPrevio * 100.0) / 100.0);
                }

                // DATOS PARA GRÁFICA 2: COMPARATIVA DE INGRESOS POR SUCURSAL (DESGLOSADA)
                List<String> nombresSucursales = new ArrayList<>();
                List<Double> sucursalesHospedaje = new ArrayList<>();
                List<Double> sucursalesExtras = new ArrayList<>();
                for (Hoteles h : hoteles) {
                        nombresSucursales.add(h.getName());
                        List<Reservacion> resHotel = reservasEfectivas.stream()
                                        .filter(r -> r.getHotel() != null && r.getHotel().getId().equals(h.getId()))
                                        .toList();

                        double extra = resHotel.stream()
                                        .mapToDouble(r -> r.getCargosExtra() != null ? r.getCargosExtra() : 0.0).sum();
                        double total = resHotel.stream().mapToDouble(r -> r.getTotal() != null ? r.getTotal() : 0.0)
                                        .sum();

                        sucursalesExtras.add(Math.round(extra * 100.0) / 100.0);
                        sucursalesHospedaje.add(Math.round(Math.max(0.0, total - extra) * 100.0) / 100.0);
                }

                // DATOS PARA GRÁFICA 3: MIX DE INGRESOS POR CATEGORÍA DE HABITACIÓN
                Map<String, Double> mapaCategorias = new LinkedHashMap<>();
                Map<String, Long> nochesPorCategoria = new HashMap<>();
                for (Tipos_Habitacion t : tiposRepo.findAll()) {
                        mapaCategorias.put(t.getNombre(), 0.0);
                        nochesPorCategoria.put(t.getNombre(), 0L);
                }
                for (Reservacion r : reservasEfectivas) {
                        if (r.getHabitacion() != null && r.getHabitacion().getTipoHabitacion() != null) {
                                String cat = r.getHabitacion().getTipoHabitacion().getNombre();
                                mapaCategorias.put(cat,
                                                mapaCategorias.getOrDefault(cat, 0.0)
                                                                + (r.getTotal() != null ? r.getTotal() : 0.0));
                                nochesPorCategoria.put(cat,
                                                nochesPorCategoria.getOrDefault(cat, 0L)
                                                                + (r.getNoches() != null ? r.getNoches() : 1));
                        }
                }

                // MOTOR DE SUGERENCIAS INTELIGENTES (SEMÁFORO DE DECISIONES)
                List<AlertaEstrategica> alertas = new ArrayList<>();

                // Regla 1: Detectar el mes más débil para sugerir campaña promocional
                String[] nombresMeses = { "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio", "Julio", "Agosto",
                                "Septiembre", "Octubre", "Noviembre", "Diciembre" };
                int idxMesMenor = 0;
                int idxMesMayor = 0;
                for (int i = 1; i < 12; i++) {
                        if (ingresosMensualesActual.get(i) < ingresosMensualesActual.get(idxMesMenor))
                                idxMesMenor = i;
                        if (ingresosMensualesActual.get(i) > ingresosMensualesActual.get(idxMesMayor))
                                idxMesMayor = i;
                }

                alertas.add(new AlertaEstrategica(
                                "warning",
                                "Temporada Baja Detectada en " + nombresMeses[idxMesMenor],
                                "El mes de " + nombresMeses[idxMesMenor] + " registra el menor flujo de ingresos...",
                                "Lanzar oferta promocional de -15% a Clientes VIP...",
                                "/gerencia/estrategia?accion=promoVip&descuento=15")); // URL

                alertas.add(new AlertaEstrategica(
                                "success",
                                "Pico de Alta Demanda en " + nombresMeses[idxMesMayor],
                                "El mes de " + nombresMeses[idxMesMayor] + " lidera la facturación...",
                                "Aplicar estrategia de Yield Management (+10% en temporada).",
                                "/gerencia/estrategia?accion=nuevaTemporada&aumento=10")); // URL
                // ...
                // AL MODELO (agrega estas líneas):
                model.addAttribute("kpiAlos", kpiAlos);
                model.addAttribute("kpiCostoFuga", costoFugaCancelaciones);
                model.addAttribute("chartSucursalesHospedaje", sucursalesHospedaje);
                model.addAttribute("chartSucursalesExtras", sucursalesExtras);
                model.addAttribute("chartCategoriasNoches", new ArrayList<>(nochesPorCategoria.values()));

                model.addAttribute("aniosDisponibles", obtenerAniosDisponiblesDinamicos(todasReservas));
                model.addAttribute("anioSel", anioSeleccionado);
                model.addAttribute("anioAnterior", anioAnterior);
                model.addAttribute("idHotelSel", idHotel);
                model.addAttribute("hoteles", hoteles);

                model.addAttribute("kpiIngresos", ingresosTotales);
                model.addAttribute("kpiReservasEfectivas", reservasEfectivas.size());
                model.addAttribute("kpiNochesVendidas", nochesVendidas);
                model.addAttribute("kpiAdr", kpiAdr);
                model.addAttribute("kpiOcupacion", kpiOcupacion);
                model.addAttribute("kpiRevPar", kpiRevPar);
                model.addAttribute("kpiCancelacion", kpiTasaCancelacion);

                model.addAttribute("chartMesesActual", ingresosMensualesActual);
                model.addAttribute("chartMesesPrevio", ingresosMensualesPrevio);
                model.addAttribute("chartSucursalesLabels", nombresSucursales);
                model.addAttribute("chartCategoriasLabels", new ArrayList<>(mapaCategorias.keySet()));
                model.addAttribute("chartCategoriasData", new ArrayList<>(mapaCategorias.values()));
                model.addAttribute("alertasEstrategicas", alertas);

                return "gerente-dashboard";
        }

        // =========================================================================
        // VISTA 2: CENTRO DE DECISIONES COMERCIALES (/gerencia/estrategia)
        // =========================================================================
        @GetMapping("/gerencia/estrategia")
        public String estrategiaComercial(Model model, Authentication auth) {
                cargarUsuarioEnModelo(auth, model);

                int anioActual = LocalDate.now().getYear();
                List<Tipos_Habitacion> tipos = tiposRepo.findAll();
                List<Reservacion> todasReservas = reservacionRepo.findAllConDetalles();

                // Filtrar solo reservaciones efectivas (No canceladas) para estadísticas reales
                List<Reservacion> reservasEfectivas = todasReservas.stream()
                                .filter(r -> r.getEstatusEstancia() == null
                                                || !r.getEstatusEstancia().equalsIgnoreCase("Cancelada"))
                                .toList();

                // 1. Calcular métricas reales por cada Categoría de Habitación
                // (Tipos_Habitacion)
                List<CategoriaMetricaDTO> metricasCategorias = new ArrayList<>();
                for (Tipos_Habitacion t : tipos) {
                        long reservasHist = reservasEfectivas.stream()
                                        .filter(r -> r.getHabitacion() != null
                                                        && r.getHabitacion().getTipoHabitacion() != null
                                                        && r.getHabitacion().getTipoHabitacion().getId_tipo()
                                                                        .equals(t.getId_tipo()))
                                        .count();

                        List<Reservacion> reservasAnioCat = reservasEfectivas.stream()
                                        .filter(r -> r.getFechaLlegada() != null
                                                        && r.getFechaLlegada().getYear() == anioActual)
                                        .filter(r -> r.getHabitacion() != null
                                                        && r.getHabitacion().getTipoHabitacion() != null
                                                        && r.getHabitacion().getTipoHabitacion().getId_tipo()
                                                                        .equals(t.getId_tipo()))
                                        .toList();

                        long nochesAnio = reservasAnioCat.stream()
                                        .mapToLong(r -> r.getNoches() != null ? r.getNoches() : 1)
                                        .sum();

                        double ingresoAnio = reservasAnioCat.stream()
                                        .mapToDouble(r -> r.getTotal() != null ? r.getTotal() : 0.0)
                                        .sum();

                        metricasCategorias.add(new CategoriaMetricaDTO(
                                        t.getId_tipo(),
                                        t.getNombre(),
                                        t.getCapacidad(),
                                        t.getDescripcion(),
                                        t.getPrecioBase(),
                                        reservasHist,
                                        nochesAnio,
                                        ingresoAnio));
                }

                // 2. Agrupar clientes reales por correo para obtener el Ranking de Clientes
                // Frecuentes (Top 15)
                Map<String, List<Reservacion>> reservasPorCorreo = new HashMap<>();
                for (Reservacion r : reservasEfectivas) {
                        if (r.getCorreoHuesped() != null && !r.getCorreoHuesped().isBlank()) {
                                String key = r.getCorreoHuesped().trim().toLowerCase();
                                reservasPorCorreo.computeIfAbsent(key, k -> new ArrayList<>()).add(r);
                        }
                }

                List<ClienteFrecuenteDTO> topClientes = reservasPorCorreo.entrySet().stream()
                                .map(entry -> {
                                        List<Reservacion> lista = entry.getValue();
                                        Reservacion muestra = lista.get(0);
                                        long estancias = lista.size();
                                        long noches = lista.stream()
                                                        .mapToLong(r -> r.getNoches() != null ? r.getNoches() : 1)
                                                        .sum();
                                        double gasto = lista.stream()
                                                        .mapToDouble(r -> r.getTotal() != null ? r.getTotal() : 0.0)
                                                        .sum();
                                        LocalDate ultima = lista.stream()
                                                        .map(Reservacion::getFechaLlegada)
                                                        .filter(f -> f != null)
                                                        .max(LocalDate::compareTo)
                                                        .orElse(LocalDate.now());
                                        // NUEVO CÁLCULO
                                        long diasInactivo = java.time.temporal.ChronoUnit.DAYS.between(ultima,
                                                        LocalDate.now());

                                        return new ClienteFrecuenteDTO(
                                                        muestra.getNombreHuesped(),
                                                        muestra.getCorreoHuesped(),
                                                        muestra.getTelefonoHuesped() != null
                                                                        ? muestra.getTelefonoHuesped()
                                                                        : "S/N",
                                                        estancias, noches, gasto, ultima, diasInactivo);
                                })
                                .sorted(Comparator.comparingDouble(ClienteFrecuenteDTO::gastoAcumulado).reversed())
                                .limit(15)
                                .toList();

                model.addAttribute("metricasCategorias", metricasCategorias);
                model.addAttribute("topClientes", topClientes);
                model.addAttribute("anioActual", anioActual);
                // Enviar temporadas actuales a la vista
                model.addAttribute("listaTemporadas", tarifaTemporadaRepo.findAll());
                model.addAttribute("listaTipos", tipos);

                return "gerente-estrategia";
        }

        // ACCIÓN 3: CREAR NUEVA TARIFA DE TEMPORADA
        @PostMapping("/gerencia/estrategia/temporada/guardar")
        public String guardarTemporada(
                        @RequestParam("nombreTemporada") String nombreTemporada,
                        @RequestParam("idTipo") Integer idTipo,
                        @RequestParam("fechaInicio") LocalDate fechaInicio,
                        @RequestParam("fechaFin") LocalDate fechaFin,
                        @RequestParam("precioNoche") Double precioNoche,
                        RedirectAttributes redirectAttributes) {

                if (fechaInicio == null || fechaFin == null || fechaInicio.isAfter(fechaFin)) {
                        redirectAttributes.addFlashAttribute("error",
                                        "La fecha de inicio no puede ser posterior a la fecha de fin.");
                        return "redirect:/gerencia/estrategia";
                }

                Tipos_Habitacion tipo = tiposRepo.findById(idTipo).orElse(null);
                if (tipo == null) {
                        redirectAttributes.addFlashAttribute("error", "Categoría de habitación no válida.");
                        return "redirect:/gerencia/estrategia";
                }

                com.proyecto_ing_software.proyecto.models.TarifaTemporada temporada = new com.proyecto_ing_software.proyecto.models.TarifaTemporada();
                temporada.setNombreTemporada(nombreTemporada.trim());
                temporada.setTipoHabitacion(tipo);
                temporada.setFechaInicio(fechaInicio);
                temporada.setFechaFin(fechaFin);
                temporada.setPrecioNoche(Math.round(precioNoche * 100.0) / 100.0);

                tarifaTemporadaRepo.save(temporada);
                redirectAttributes.addFlashAttribute("exito",
                                "Temporada '" + temporada.getNombreTemporada() + "' registrada exitosamente.");
                return "redirect:/gerencia/estrategia";
        }

        // ACCIÓN 4: ELIMINAR TARIFA DE TEMPORADA
        @PostMapping("/gerencia/estrategia/temporada/eliminar")
        public String eliminarTemporada(
                        @RequestParam("idTarifa") Long idTarifa,
                        RedirectAttributes redirectAttributes) {
                tarifaTemporadaRepo.deleteById(idTarifa);
                redirectAttributes.addFlashAttribute("exito",
                                "Temporada eliminada correctamente. Las nuevas cotizaciones usarán la tarifa base.");
                return "redirect:/gerencia/estrategia";
        }

        // ACCIÓN 1: ACTUALIZAR TARIFA BASE REAL EN LA BASE DE DATOS (Tipos_Habitacion)
        @PostMapping("/gerencia/estrategia/ajustar-tarifa")
        public String ajustarTarifaCategoria(
                        @RequestParam("idTipo") Integer idTipo,
                        @RequestParam("nuevoPrecio") Double nuevoPrecio,
                        RedirectAttributes redirectAttributes) {

                if (nuevoPrecio == null || nuevoPrecio < 100) {
                        redirectAttributes.addFlashAttribute("error",
                                        "El precio base debe ser mayor o igual a $100.00 MXN.");
                        return "redirect:/gerencia/estrategia";
                }

                Tipos_Habitacion tipo = tiposRepo.findById(idTipo).orElse(null);
                if (tipo == null) {
                        redirectAttributes.addFlashAttribute("error",
                                        "No se encontró la categoría de habitación seleccionada.");
                        return "redirect:/gerencia/estrategia";
                }

                double precioAnterior = tipo.getPrecioBase();
                tipo.setPrecioBase(Math.round(nuevoPrecio * 100.0) / 100.0);
                tiposRepo.save(tipo);

                redirectAttributes.addFlashAttribute("exito",
                                "Tarifa oficial actualizada en BD para '" + tipo.getNombre() + "': de $" +
                                                String.format("%,.2f", precioAnterior) + " a $"
                                                + String.format("%,.2f", tipo.getPrecioBase())
                                                + " MXN / noche.");
                return "redirect:/gerencia/estrategia";
        }

        // ACCIÓN 2: ENVIAR PROMOCIÓN REAL POR CORREO ELECTRÓNICO A CLIENTE FRECUENTE
        @PostMapping("/gerencia/estrategia/enviar-oferta")
        public String enviarOfertaClienteVip(
                        @RequestParam("correoDestino") String correoDestino,
                        @RequestParam("nombreDestino") String nombreDestino,
                        @RequestParam("codigoCupon") String codigoCupon,
                        @RequestParam("porcentajeDescuento") Integer porcentajeDescuento,
                        @RequestParam("mensajePersonalizado") String mensajePersonalizado,
                        RedirectAttributes redirectAttributes) {

                try {
                        emailService.enviarCorreoPromocionVip(
                                        correoDestino.trim(),
                                        nombreDestino.trim(),
                                        codigoCupon.trim().toUpperCase(),
                                        porcentajeDescuento,
                                        mensajePersonalizado.trim());
                        String codigoLimpio = codigoCupon.trim().toUpperCase();
                        com.proyecto_ing_software.proyecto.models.CuponDescuento cupon = cuponRepo
                                        .findByCodigoIgnoreCase(codigoLimpio)
                                        .orElse(new com.proyecto_ing_software.proyecto.models.CuponDescuento());

                        cupon.setCodigo(codigoLimpio);
                        cupon.setCorreoAsociado(correoDestino.trim().toLowerCase());
                        cupon.setPorcentajeDescuento(porcentajeDescuento);
                        cupon.setFechaExpiracion(LocalDate.now().plusDays(30));
                        cupon.setUsado(false);
                        cupon.setFolioReservacionCanjeada(null);
                        cuponRepo.save(cupon);
                        redirectAttributes.addFlashAttribute("exito",
                                        "Promoción VIP (" + codigoCupon.toUpperCase() + " -" + porcentajeDescuento
                                                        + "%) enviada por correo exitosamente a " + nombreDestino + " ("
                                                        + correoDestino + ").");
                } catch (Exception e) {
                        redirectAttributes.addFlashAttribute("error",
                                        "No se pudo enviar el correo a " + correoDestino
                                                        + ": verifica la conexión SMTP (" + e.getMessage()
                                                        + ").");
                }

                return "redirect:/gerencia/estrategia";
        }

        // Ruta del chat para que el botón del sidebar funcione desde ya
        @GetMapping("/gerencia/asistente/chat")
        public String mostrarVistaChatGerente(
                        @RequestParam(required = false) String chatId,
                        Authentication auth,
                        Model model) {
                cargarUsuarioEnModelo(auth, model);
                String email = auth.getName();
                Usuario usuario = usuarioRepository.findByEmail(email).orElseThrow();

                if (chatId == null || chatId.isEmpty()) {
                        chatId = UUID.randomUUID().toString();
                        ConversacionUsuario nuevaConv = new ConversacionUsuario(
                                        chatId,
                                        usuario,
                                        "Chat (" + chatId.substring(0, 8) + "...)");
                        conversacionUsuarioRepository.save(nuevaConv);
                } else {
                        boolean esSuyo = conversacionUsuarioRepository.existsByConversationIdAndUsuarioEmail(chatId,
                                        email);
                        if (!esSuyo) {
                                return "redirect:/gerencia/asistente/chat";
                        }
                }

                List<ConversacionUsuario> misConversaciones = conversacionUsuarioRepository
                                .findByUsuarioEmailOrderByFechaCreacionDesc(email);

                model.addAttribute("chatIdActual", chatId);
                model.addAttribute("conversaciones", misConversaciones);
                model.addAttribute("urlRegreso", "/gerencia/dashboard");

                return "asistente";
        }

        // =========================================================================
        // VISTA 3: GENERADOR DE REPORTES EJECUTIVOS (/gerencia/reportes)
        // =========================================================================
        @GetMapping("/gerencia/reportes")
        public String reportesEjecutivos(
                        @RequestParam(value = "anio", required = false) Integer anio,
                        @RequestParam(value = "idHotel", required = false) Integer idHotel,
                        Model model,
                        Authentication auth) {

                cargarUsuarioEnModelo(auth, model);

                int anioSeleccionado = (anio != null) ? anio : LocalDate.now().getYear();
                List<Hoteles> hoteles = hotelesRepo.findByActivo(true);
                List<Habitaciones> todasHabitaciones = habitacionesRepo.findAllActiveHotelsHabitaciones();
                List<Reservacion> todasReservas = reservacionRepo.findAllConDetalles();

                String nombreSucursalReporte = "Todas las Sucursales (Consolidado Global)";
                if (idHotel != null) {
                        nombreSucursalReporte = hoteles.stream()
                                        .filter(h -> h.getId().equals(idHotel))
                                        .map(Hoteles::getName)
                                        .findFirst()
                                        .orElse("Sucursal Seleccionada");
                }

                long numCuartosDisponibles = todasHabitaciones.stream()
                                .filter(h -> idHotel == null
                                                || (h.getHotel() != null && h.getHotel().getId().equals(idHotel)))
                                .count();
                if (numCuartosDisponibles == 0)
                        numCuartosDisponibles = 1;

                String[] nombresMeses = {
                                "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
                                "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
                };

                // 1. CONSTRUIR DESGLOSE MENSUAL DEL AÑO SELECCIONADO
                List<FilaReporteMensualDTO> tablaMensual = new ArrayList<>();
                long sumReservasEfec = 0;
                long sumReservasCanc = 0;
                long sumNoches = 0;
                double sumHospedaje = 0.0;
                double sumExtras = 0.0;
                double sumTotalNeto = 0.0;

                for (int m = 1; m <= 12; m++) {
                        final int mesActual = m;
                        int diasMes = java.time.YearMonth.of(anioSeleccionado, mesActual).lengthOfMonth();
                        long capacidadCuartosNocheMes = numCuartosDisponibles * diasMes;

                        List<Reservacion> reservasMes = todasReservas.stream()
                                        .filter(r -> r.getFechaLlegada() != null
                                                        && r.getFechaLlegada().getYear() == anioSeleccionado
                                                        && r.getFechaLlegada().getMonthValue() == mesActual)
                                        .filter(r -> idHotel == null || (r.getHotel() != null
                                                        && r.getHotel().getId().equals(idHotel)))
                                        .toList();

                        List<Reservacion> efectivasMes = reservasMes.stream()
                                        .filter(r -> r.getEstatusEstancia() == null
                                                        || !r.getEstatusEstancia().equalsIgnoreCase("Cancelada"))
                                        .toList();

                        long efecCount = efectivasMes.size();
                        long cancCount = reservasMes.size() - efecCount;
                        long nochesMes = efectivasMes.stream().mapToLong(r -> r.getNoches() != null ? r.getNoches() : 1)
                                        .sum();

                        double extrasMes = efectivasMes.stream()
                                        .mapToDouble(r -> r.getCargosExtra() != null ? r.getCargosExtra() : 0.0)
                                        .sum();
                        double totalMes = efectivasMes.stream()
                                        .mapToDouble(r -> r.getTotal() != null ? r.getTotal() : 0.0)
                                        .sum();
                        double hospedajeMes = Math.max(0.0, totalMes - extrasMes);

                        double adrMes = (nochesMes > 0) ? (totalMes / nochesMes) : 0.0;
                        double occMes = Math.min(100.0, ((double) nochesMes / capacidadCuartosNocheMes) * 100.0);

                        tablaMensual.add(new FilaReporteMensualDTO(
                                        mesActual,
                                        nombresMeses[mesActual - 1],
                                        efecCount,
                                        cancCount,
                                        nochesMes,
                                        hospedajeMes,
                                        extrasMes,
                                        totalMes,
                                        adrMes,
                                        occMes));

                        sumReservasEfec += efecCount;
                        sumReservasCanc += cancCount;
                        sumNoches += nochesMes;
                        sumHospedaje += hospedajeMes;
                        sumExtras += extrasMes;
                        sumTotalNeto += totalMes;
                }

                int diasDelAnio = Year.of(anioSeleccionado).length();
                double adrGlobalAnio = (sumNoches > 0) ? (sumTotalNeto / sumNoches) : 0.0;
                double occGlobalAnio = Math.min(100.0,
                                ((double) sumNoches / (numCuartosDisponibles * diasDelAnio)) * 100.0);

                // 2. CONSTRUIR TABLA COMPARATIVA MULTIANUAL (2021 - 2026)
                // 2. CONSTRUIR TABLA COMPARATIVA MULTIANUAL DINÁMICA (Incluye 2027+ si hay
                // reservas)
                List<Integer> aniosDinamicos = obtenerAniosDisponiblesDinamicos(todasReservas);
                List<FilaReporteAnualDTO> tablaMultianual = new ArrayList<>();
                for (int a : aniosDinamicos) {
                        List<Reservacion> reservasAnio = todasReservas.stream()
                                        .filter(r -> r.getFechaLlegada() != null && r.getFechaLlegada().getYear() == a)
                                        .filter(r -> idHotel == null || (r.getHotel() != null
                                                        && r.getHotel().getId().equals(idHotel)))
                                        .toList();

                        List<Reservacion> efectivasAnio = reservasAnio.stream()
                                        .filter(r -> r.getEstatusEstancia() == null
                                                        || !r.getEstatusEstancia().equalsIgnoreCase("Cancelada"))
                                        .toList();

                        long efecA = efectivasAnio.size();
                        long cancA = reservasAnio.size() - efecA;
                        long nochesA = efectivasAnio.stream().mapToLong(r -> r.getNoches() != null ? r.getNoches() : 1)
                                        .sum();
                        double extrasA = efectivasAnio.stream()
                                        .mapToDouble(r -> r.getCargosExtra() != null ? r.getCargosExtra() : 0.0).sum();
                        double totalA = efectivasAnio.stream()
                                        .mapToDouble(r -> r.getTotal() != null ? r.getTotal() : 0.0).sum();
                        double hospA = Math.max(0.0, totalA - extrasA);
                        double adrA = (nochesA > 0) ? (totalA / nochesA) : 0.0;
                        double ticketProm = (efecA > 0) ? (totalA / efecA) : 0.0;

                        tablaMultianual.add(new FilaReporteAnualDTO(
                                        a, efecA, cancA, nochesA, hospA, extrasA, totalA, adrA, ticketProm));
                }

                model.addAttribute("aniosDisponibles", aniosDinamicos);

                model.addAttribute("aniosDisponibles", List.of(2026, 2025, 2024, 2023, 2022, 2021));
                model.addAttribute("anioSel", anioSeleccionado);
                model.addAttribute("idHotelSel", idHotel);
                model.addAttribute("hoteles", hoteles);
                model.addAttribute("nombreSucursalReporte", nombreSucursalReporte);
                model.addAttribute("fechaEmision", LocalDate.now());

                model.addAttribute("tablaMensual", tablaMensual);
                model.addAttribute("sumReservasEfec", sumReservasEfec);
                model.addAttribute("sumReservasCanc", sumReservasCanc);
                model.addAttribute("sumNoches", sumNoches);
                model.addAttribute("sumHospedaje", sumHospedaje);
                model.addAttribute("sumExtras", sumExtras);
                model.addAttribute("sumTotalNeto", sumTotalNeto);
                model.addAttribute("adrGlobalAnio", adrGlobalAnio);
                model.addAttribute("occGlobalAnio", occGlobalAnio);

                model.addAttribute("tablaMultianual", tablaMultianual);

                return "gerente-reportes";
        }

        // ENDPOINT DE EXPORTACIÓN DIRECTA A ARCHIVO CSV / EXCEL
        @GetMapping(value = "/gerencia/reportes/exportar-csv", produces = "text/csv; charset=UTF-8")
        public org.springframework.http.ResponseEntity<byte[]> exportarReporteCsv(
                        @RequestParam(value = "anio", required = false) Integer anio,
                        @RequestParam(value = "idHotel", required = false) Integer idHotel) {

                int anioSeleccionado = (anio != null) ? anio : LocalDate.now().getYear();
                List<Habitaciones> todasHabitaciones = habitacionesRepo.findAllActiveHotelsHabitaciones();
                List<Reservacion> todasReservas = reservacionRepo.findAllConDetalles();

                long numCuartosDisponibles = todasHabitaciones.stream()
                                .filter(h -> idHotel == null
                                                || (h.getHotel() != null && h.getHotel().getId().equals(idHotel)))
                                .count();
                if (numCuartosDisponibles == 0)
                        numCuartosDisponibles = 1;

                String[] nombresMeses = {
                                "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
                                "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
                };

                StringBuilder sb = new StringBuilder();
                // BOM UTF-8 para que Microsoft Excel reconozca acentos automáticamente
                sb.append('\uFEFF');
                sb.append("REPORTE FINANCIERO EJECUTIVO - GRAND AURORA HOTELS (ANIO ").append(anioSeleccionado)
                                .append(")\n");
                sb.append(
                                "Mes,Reservas Efectivas,Canceladas,Noches Vendidas,Ingreso Hospedaje (MXN),Cargos Extra (MXN),Ingreso Total Neto (MXN),ADR Promedio (MXN),Ocupacion (%)\n");

                for (int m = 1; m <= 12; m++) {
                        final int mesActual = m;
                        int diasMes = java.time.YearMonth.of(anioSeleccionado, mesActual).lengthOfMonth();
                        long capacidadMes = numCuartosDisponibles * diasMes;

                        List<Reservacion> reservasMes = todasReservas.stream()
                                        .filter(r -> r.getFechaLlegada() != null
                                                        && r.getFechaLlegada().getYear() == anioSeleccionado
                                                        && r.getFechaLlegada().getMonthValue() == mesActual)
                                        .filter(r -> idHotel == null || (r.getHotel() != null
                                                        && r.getHotel().getId().equals(idHotel)))
                                        .toList();

                        List<Reservacion> efectivasMes = reservasMes.stream()
                                        .filter(r -> r.getEstatusEstancia() == null
                                                        || !r.getEstatusEstancia().equalsIgnoreCase("Cancelada"))
                                        .toList();

                        long efec = efectivasMes.size();
                        long canc = reservasMes.size() - efec;
                        long noches = efectivasMes.stream().mapToLong(r -> r.getNoches() != null ? r.getNoches() : 1)
                                        .sum();
                        double extras = efectivasMes.stream()
                                        .mapToDouble(r -> r.getCargosExtra() != null ? r.getCargosExtra() : 0.0).sum();
                        double total = efectivasMes.stream().mapToDouble(r -> r.getTotal() != null ? r.getTotal() : 0.0)
                                        .sum();
                        double hosp = Math.max(0.0, total - extras);
                        double adr = (noches > 0) ? (total / noches) : 0.0;
                        double occ = Math.min(100.0, ((double) noches / capacidadMes) * 100.0);

                        sb.append(nombresMeses[mesActual - 1]).append(",")
                                        .append(efec).append(",")
                                        .append(canc).append(",")
                                        .append(noches).append(",")
                                        .append(String.format(java.util.Locale.US, "%.2f", hosp)).append(",")
                                        .append(String.format(java.util.Locale.US, "%.2f", extras)).append(",")
                                        .append(String.format(java.util.Locale.US, "%.2f", total)).append(",")
                                        .append(String.format(java.util.Locale.US, "%.2f", adr)).append(",")
                                        .append(String.format(java.util.Locale.US, "%.1f", occ)).append("%\n");
                }

                String filename = "Reporte_Ejecutivo_GrandAurora_" + anioSeleccionado + ".csv";
                byte[] bytes = sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);

                return org.springframework.http.ResponseEntity.ok()
                                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION,
                                                "attachment; filename=\"" + filename + "\"")
                                .body(bytes);
        }
}