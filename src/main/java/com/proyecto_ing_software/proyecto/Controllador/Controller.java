package com.proyecto_ing_software.proyecto.Controllador;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.proyecto_ing_software.proyecto.Reservacion;
import com.proyecto_ing_software.proyecto.ReservationService;
import com.proyecto_ing_software.proyecto.models.Habitaciones;
import com.proyecto_ing_software.proyecto.models.Hoteles;
import com.proyecto_ing_software.proyecto.models.Tipos_Habitacion;
import com.proyecto_ing_software.proyecto.repository.HabitacionesRepository;
import com.proyecto_ing_software.proyecto.repository.HotelesRepository;
import com.proyecto_ing_software.proyecto.repository.TiposHabitacionRepository;

@RestController
@RequestMapping("/api")
public class Controller {
    @Autowired 
    private HabitacionesRepository habitacionesRepo;
    @Autowired 
    private TiposHabitacionRepository tiposHabitacionRepo;

    @Autowired
    private ReservationService reservationService;

    @Autowired 
    private HotelesRepository hotelesRepo;

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("reservations", reservationService.getAll());
        return "index";
    }

    @GetMapping("/reservacion")
    public String showCreateForm(Model model) {
        model.addAttribute("reservation", new Reservacion());
        return "reservacion";
    }

    @GetMapping("/reservacion/editar/{folio}")
    public String showEditForm(@PathVariable String folio, Model model) {
        model.addAttribute("reservation", reservationService.getByFolio(folio));
        return "reservacion";
    }

    @PostMapping("/reservacion/guardar")
    public String saveReservation(@ModelAttribute Reservacion reservation) {
        reservationService.saveOrUpdate(reservation);
        return "redirect:/";
    }

    @GetMapping("/reservacion/eliminar/{folio}")
    public String deleteReservation(@PathVariable String folio) {
        reservationService.delete(folio);
        return "redirect:/";
    }

    //¿Qué habitaciones están disponibles en un hotel en específico?
    @GetMapping("/habitaciones-disponibles/{idHotel}")
    public ResponseEntity<List<Habitaciones>> habitacionesHotelEspecifico(@PathVariable Integer idHotel){
        List<Habitaciones> habitaciones = habitacionesRepo.findByHotelIdAndEstado(idHotel, "Disponible");
        return ResponseEntity.ok(habitaciones);
    }

    //¿Cuál es el precio de las habitaciones para n personas?
    @GetMapping("/capacidad")
    public ResponseEntity<List<Tipos_Habitacion>> obtenerPorCapacidad(@RequestParam Integer personas) {
        List<Tipos_Habitacion> tipos = tiposHabitacionRepo.findByCapacidad(personas);
        return ResponseEntity.ok(tipos);
    }

    //¿Cuántas habitaciones hay por hotel?
    @GetMapping("/habitaciones-por-hotel")
    public ResponseEntity<Long> habitacionesPorHotel(@RequestParam Integer idHotel){
        Long habitaciones = habitacionesRepo.countByHotelId(idHotel);
        return ResponseEntity.ok(habitaciones);
    }

    //¿Qué tipos de habitaciones existen?
    @GetMapping("/tipos-habitaciones")
    public ResponseEntity<List<Tipos_Habitacion>> tiposHabitacion(){
        List<Tipos_Habitacion> tipos = tiposHabitacionRepo.findAll(Sort.by("nombre"));
        return ResponseEntity.ok(tipos);
    }

    //¿Cuántas habitaciones están en mantenimiento?
    @GetMapping("/habitaciones-mantenimiento")
    public ResponseEntity<Long> mantenimiento(){
        Long mantenimiento = habitacionesRepo.countByEstado("Mantenimiento");
        return ResponseEntity.ok(mantenimiento);
    }

    //¿Cuál es el precio promedio de las habitaciones?
    @GetMapping("/precio-promedio")
    public ResponseEntity<Double> precioPromedio(){
        Double promedio = tiposHabitacionRepo.obtenerPrecioPromedio();
        return ResponseEntity.ok(promedio);
    }

    //¿Qué habitaciones tiene capacidad para 4 huéspedes?
    @GetMapping("/capacidad-4-huespedes")
    public ResponseEntity<List<Tipos_Habitacion>> capacidad4(){
        List<Tipos_Habitacion> capacidad = tiposHabitacionRepo.findByCapacidad(4);
        return ResponseEntity.ok(capacidad);
    }

    // ¿Hay habitaciones disponibles en un hotel en un piso en particular?
    @GetMapping("/habitaciones/disponibles-piso")
    public ResponseEntity<List<Habitaciones>> obtenerDisponiblesPorPiso(
            @RequestParam Integer idHotel,
            @RequestParam Integer piso) {
        List<Habitaciones> resultado = habitacionesRepo.findByHotelIdAndPisoAndEstado(idHotel, piso, "Disponible");
        return ResponseEntity.ok(resultado);
    }

    // ¿Qué habitaciones en un hotel NO se encuentran disponibles actualmente?
    @GetMapping("/habitaciones/no-disponibles")
    public ResponseEntity<List<Habitaciones>> obtenerNoDisponiblesPorHotel(@RequestParam Integer idHotel) {
        List<Habitaciones> resultado = habitacionesRepo.findByHotelIdAndEstadoNot(idHotel, "Disponible");
        return ResponseEntity.ok(resultado);
    }

    // ¿Existen habitaciones en los pisos superiores al piso N?
    @GetMapping("/habitaciones/pisos-superiores")
    public ResponseEntity<List<Habitaciones>> obtenerHabitacionesPisosSuperiores(@RequestParam Integer piso) {
        List<Habitaciones> resultado = habitacionesRepo.findByPisoGreaterThanEqualAndEstado(piso, "Disponible");
        return ResponseEntity.ok(resultado);
    }

    // ¿Qué habitaciones están disponibles en la planta baja?
    @GetMapping("/habitaciones/planta-baja")
    public ResponseEntity<List<Habitaciones>> obtenerHabitacionesPlantaBaja() {
        List<Habitaciones> resultado = habitacionesRepo.findByPisoAndEstado(1, "Disponible");
        return ResponseEntity.ok(resultado);
    }

    // ¿Qué habitaciones de un hotel están disponibles en un rango de pisos?
    @GetMapping("/habitaciones/rango-pisos")
    public ResponseEntity<List<Habitaciones>> obtenerHabitacionesPorRangoPisos(
            @RequestParam Integer idHotel,
            @RequestParam Integer pisoMin,
            @RequestParam Integer pisoMax) {
        List<Habitaciones> resultado = habitacionesRepo.findByHotelIdAndPisoBetweenAndEstado(idHotel, pisoMin, pisoMax, "Disponible");
        return ResponseEntity.ok(resultado);
    }

    // ¿Qué habitaciones disponibles en un hotel cuestan menos de cierta cantidad?
    @GetMapping("/habitaciones/precio-maximo-hotel")
    public ResponseEntity<List<Habitaciones>> obtenerHabitacionesBaratasPorHotel(
            @RequestParam Integer idHotel,
            @RequestParam Double precio) {
        List<Habitaciones> resultado = habitacionesRepo.findByHotelIdAndEstadoAndTipoHabitacionPrecioBaseLessThanEqual(idHotel, "Disponible", precio);
        return ResponseEntity.ok(resultado);
    }

    // ¿Existen habitaciones familiares (capacidad >= 4) disponibles en un hotel específico?
    @GetMapping("/habitaciones/familiares-disponibles")
    public ResponseEntity<List<Habitaciones>> obtenerHabitacionesFamiliaresDisponibles(
            @RequestParam Integer idHotel,
            @RequestParam(defaultValue = "4") Integer capacidad) {
        List<Habitaciones> resultado = habitacionesRepo.findByHotelIdAndEstadoAndTipoHabitacionCapacidadGreaterThanEqual(idHotel, "Disponible", capacidad);
        return ResponseEntity.ok(resultado);
    }

    // Quiero ver las opciones disponibles en Cancún para 2 personas con su precio y hotel
    @GetMapping("/habitaciones/busqueda-ciudad-capacidad")
    public ResponseEntity<List<Habitaciones>> obtenerDisponiblesPorCiudadYCapacidad(
            @RequestParam String ciudad,
            @RequestParam Integer capacidad) {
        List<Habitaciones> resultado = habitacionesRepo.findByHotelCiudadIgnoreCaseAndTipoHabitacionCapacidadAndEstado(ciudad, capacidad, "Disponible");
        return ResponseEntity.ok(resultado);
    }

    // Muestra las habitaciones Suite en hoteles activos que no superen los $2,000 por noche
    @GetMapping("/habitaciones/suites-economicas")
    public ResponseEntity<List<Habitaciones>> obtenerSuitesEconomicas(
            @RequestParam(defaultValue = "Suite") String tipoNombre,
            @RequestParam Double precioMax) {
        List<Habitaciones> resultado = habitacionesRepo.findByTipoHabitacionNombreContainingIgnoreCaseAndHotelActivoTrueAndTipoHabitacionPrecioBaseLessThanEqual(tipoNombre, precioMax);
        return ResponseEntity.ok(resultado);
    }

    // ¿Qué habitaciones para familias (4+ personas) están disponibles en pisos bajos (piso 1 o 2)?
    @GetMapping("/habitaciones/familiares-pisos-bajos")
    public ResponseEntity<List<Habitaciones>> obtenerFamiliaresPisosBajos(
            @RequestParam(defaultValue = "4") Integer capacidadMin,
            @RequestParam(defaultValue = "2") Integer pisoMax) {
        List<Habitaciones> resultado = habitacionesRepo.findByTipoHabitacionCapacidadGreaterThanEqualAndPisoLessThanEqualAndEstado(capacidadMin, pisoMax, "Disponible");
        return ResponseEntity.ok(resultado);
    }

    // ¿Cuáles son las habitaciones de un hotel específico ordenadas de la más barata a la más cara?
    @GetMapping("/habitaciones/ordenadas-precio")
    public ResponseEntity<List<Habitaciones>> obtenerHabitacionesOrdenadasPorPrecio(@RequestParam Integer idHotel) {
        List<Habitaciones> resultado = habitacionesRepo.findByHotelIdOrderByTipoHabitacionPrecioBaseAsc(idHotel);
        return ResponseEntity.ok(resultado);
    }

    // ¿Qué habitaciones están en mantenimiento en hoteles de una ciudad específica?
    @GetMapping("/habitaciones/mantenimiento-ciudad")
    public ResponseEntity<List<Habitaciones>> obtenerHabitacionesMantenimientoPorCiudad(@RequestParam String ciudad) {
        List<Habitaciones> resultado = habitacionesRepo.findByHotelCiudadIgnoreCaseAndEstado(ciudad, "Mantenimiento");
        return ResponseEntity.ok(resultado);
    }

    // ¿Existe alguna habitación disponible con precio mayor a $3,000 en todo el sistema?
    @GetMapping("/habitaciones/existe-alta-gama")
    public ResponseEntity<Long> existeHabitacionAltaGama(@RequestParam Double precio) {
        Long existe = habitacionesRepo.countByEstadoAndTipoHabitacionPrecioBaseGreaterThan("Disponible", precio);
        return ResponseEntity.ok(existe);
    }

    // ¿Cuántas habitaciones disponibles de tipo 'Doble' tiene un hotel en específico?
    @GetMapping("/habitaciones/conteo-tipo")
    public ResponseEntity<Long> contarHabitacionesDisponiblesPorTipo(
            @RequestParam Integer idHotel,
            @RequestParam String nombreTipo) {
        Long conteo = habitacionesRepo.countByHotelIdAndTipoHabitacionNombreIgnoreCaseAndEstado(idHotel, nombreTipo, "Disponible");
        return ResponseEntity.ok(conteo);
    }

    // ¿Qué habitaciones están ocupadas en el último piso de un hotel?
    @GetMapping("/habitaciones/ocupadas-piso")
    public ResponseEntity<List<Habitaciones>> obtenerHabitacionesOcupadasPorPiso(
            @RequestParam Integer idHotel,
            @RequestParam Integer piso) {
        List<Habitaciones> resultado = habitacionesRepo.findByHotelIdAndPisoAndEstado(idHotel, piso, "Ocupada");
        return ResponseEntity.ok(resultado);
    }

    // Muestra todas las habitaciones cuyo precio esté entre $1,200 y $2,500 en un hotel específico
    @GetMapping("/habitaciones/rango-precio-hotel")
    public ResponseEntity<List<Habitaciones>> obtenerHabitacionesPorRangoPrecio(
            @RequestParam Integer idHotel,
            @RequestParam Double precioMin,
            @RequestParam Double precioMax) {
        List<Habitaciones> resultado = habitacionesRepo.findByHotelIdAndTipoHabitacionPrecioBaseBetween(idHotel, precioMin, precioMax);
        return ResponseEntity.ok(resultado);
    }

    // ¿Cuál es la habitación disponible con mayor capacidad en una ciudad determinada?
    @GetMapping("/habitaciones/mayor-capacidad-ciudad")
    public ResponseEntity<List<Habitaciones>> obtenerMayorCapacidadPorCiudad(@RequestParam String ciudad) {
        List<Habitaciones> resultado = habitacionesRepo.findByHotelCiudadIgnoreCaseAndEstadoOrderByTipoHabitacionCapacidadDesc(ciudad, "Disponible");
        return ResponseEntity.ok(resultado);
    }

    // ¿Qué tipos de habitación cuestan menos de cierta cantidad por noche
    @GetMapping("/tipos-habitacion/precio-maximo")
    public ResponseEntity<List<Tipos_Habitacion>> obtenerTiposPorPrecioMaximo(@RequestParam Double precioMax) {
        List<Tipos_Habitacion> resultado = tiposHabitacionRepo.findByPrecioBaseLessThanEqual(precioMax);
        return ResponseEntity.ok(resultado);
    }

    // ¿Cuál es la habitación más barata?
    @GetMapping("/tipos-habitacion/mas-barata")
    public ResponseEntity<List<Tipos_Habitacion>> obtenerTipoMasBarato() {
        List<Tipos_Habitacion> resultado = tiposHabitacionRepo.findFirstByOrderByPrecioBaseAsc();
        return ResponseEntity.ok(resultado);
    }

    // ¿Cuál es la habitación más cara?
    @GetMapping("/tipos-habitacion/mas-cara")
    public ResponseEntity<List<Tipos_Habitacion>> obtenerTipoMasCaro() {
        List<Tipos_Habitacion> resultado = tiposHabitacionRepo.findFirstByOrderByPrecioBaseDesc();
        return ResponseEntity.ok(resultado);
    }

    // ¿Qué tipo de habitación tiene un precio base superior a $2500?
    @GetMapping("/tipos-habitacion/precio-superior")
    public ResponseEntity<List<Tipos_Habitacion>> obtenerTiposPrecioSuperior(@RequestParam Double precio) {
        List<Tipos_Habitacion> resultado = tiposHabitacionRepo.findByPrecioBaseGreaterThan(precio);
        return ResponseEntity.ok(resultado);
    }

    // ¿Qué tipos de habitación con capacidad para 4 personas están en un rango de precio económico?
    @GetMapping("/tipos-habitacion/capacidad-precio")
    public ResponseEntity<List<Tipos_Habitacion>> obtenerTiposPorCapacidadYPrecioMaximo(
            @RequestParam Integer capacidad,
            @RequestParam Double precioMax) {
        List<Tipos_Habitacion> resultado = tiposHabitacionRepo.findByCapacidadAndPrecioBaseLessThanEqual(capacidad, precioMax);
        return ResponseEntity.ok(resultado);
    }

    // ¿Qué hoteles en una ciudad específica tienen habitaciones disponibles para 4 personas?
    @GetMapping("/hoteles/con-disponibilidad-familiar")
    public ResponseEntity<List<Hoteles>> obtenerHotelesConDisponibilidadFamiliar(
            @RequestParam String ciudad,
            @RequestParam(defaultValue = "4") Integer capacidad) {
        List<Hoteles> resultado = hotelesRepo.findDistinctByCiudadIgnoreCaseAndHabitacionesEstadoAndHabitacionesTipoHabitacionCapacidadGreaterThanEqual(
                ciudad, "Disponible", capacidad
        );
        return ResponseEntity.ok(resultado);
    }
    // ¿Qué hoteles activos cuentan con habitaciones tipo 'Suite' a un precio menor o igual a cierta cantidad?
    @GetMapping("/hoteles/con-suite-economica")
    public ResponseEntity<List<Hoteles>> obtenerHotelesConSuiteEconomica(
            @RequestParam(defaultValue = "Suite") String nombreTipo,
            @RequestParam Double precioMax) {
        List<Hoteles> resultado = hotelesRepo.findDistinctByActivoTrueAndHabitacionesTipoHabitacionNombreContainingIgnoreCaseAndHabitacionesTipoHabitacionPrecioBaseLessThanEqual(
                nombreTipo, precioMax
        );
        return ResponseEntity.ok(resultado);
    }
    // ¿Qué hoteles en una ciudad tienen actualmente habitaciones fuera de servicio o en mantenimiento?
    @GetMapping("/hoteles/con-habitaciones-mantenimiento")
    public ResponseEntity<List<Hoteles>> obtenerHotelesConHabitacionesMantenimiento(
            @RequestParam String ciudad) {
        List<Hoteles> resultado = hotelesRepo.findDistinctByCiudadIgnoreCaseAndHabitacionesEstado(
                ciudad, "Mantenimiento"
        );
        return ResponseEntity.ok(resultado);
    }

    // ¿Qué hoteles tienen habitaciones disponibles en los pisos superiores (ej. piso 3 o superior)?
    @GetMapping("/hoteles/disponibilidad-pisos-altos")
    public ResponseEntity<List<Hoteles>> obtenerHotelesConDisponibilidadPisosAltos(
            @RequestParam(defaultValue = "3") Integer pisoMin) {
        List<Hoteles> resultado = hotelesRepo.findDistinctByHabitacionesPisoGreaterThanEqualAndHabitacionesEstado(
                pisoMin, "Disponible"
        );
        return ResponseEntity.ok(resultado);
    }

    // ¿Existe algún hotel activo en una ciudad que tenga habitaciones disponibles dentro de un rango de precio?
    @GetMapping("/hoteles/existe-opcion-presupuesto")
    public ResponseEntity<Boolean> existeHotelPorPresupuesto(
            @RequestParam String ciudad,
            @RequestParam Double precioMin,
            @RequestParam Double precioMax) {
        Boolean existe = hotelesRepo.existsByActivoTrueAndCiudadIgnoreCaseAndHabitacionesEstadoAndHabitacionesTipoHabitacionPrecioBaseBetween(
                ciudad, "Disponible", precioMin, precioMax
        );
        return ResponseEntity.ok(existe);
    }

    // ¿Qué hoteles de un determinado nombre o cadena disponen de habitaciones sencillas (capacidad = 1) disponibles?
    @GetMapping("/hoteles/cadena-disponibilidad-individual")
    public ResponseEntity<List<Hoteles>> obtenerHotelesCadenaDisponibilidadIndividual(
            @RequestParam String nombreHotel,
            @RequestParam(defaultValue = "1") Integer capacidad) {
        List<Hoteles> resultado = hotelesRepo.findDistinctByNameContainingIgnoreCaseAndHabitacionesEstadoAndHabitacionesTipoHabitacionCapacidad(
                nombreHotel, "Disponible", capacidad
        );
        return ResponseEntity.ok(resultado);
    }
}