package com.proyecto_ing_software.proyecto.Controllador;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.proyecto_ing_software.proyecto.models.Habitaciones;
import com.proyecto_ing_software.proyecto.models.Reservacion;
import com.proyecto_ing_software.proyecto.models.Tipos_Habitacion;
import com.proyecto_ing_software.proyecto.models.Usuario;
import com.proyecto_ing_software.proyecto.repository.HabitacionesRepository;
import com.proyecto_ing_software.proyecto.repository.HotelesRepository;
import com.proyecto_ing_software.proyecto.repository.ReservacionRepository;
import com.proyecto_ing_software.proyecto.repository.TiposHabitacionRepository;
import com.proyecto_ing_software.proyecto.repository.UsuarioRepository;

@RestController
@RequestMapping("/api")
public class Controller {
    @Autowired
    private HabitacionesRepository habitacionesRepo;
    @Autowired
    private TiposHabitacionRepository tiposHabitacionRepo;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ReservacionRepository reservacionRepo;

    @Autowired
    private HotelesRepository hotelesRepo;

    @GetMapping("/mis-reservaciones")
    public ResponseEntity<List<Reservacion>> obtenerMisReservaciones(Authentication authentication) {
        // Obtenemos el correo del usuario logueado a través del token JWT
        String emailUsuario = authentication.getName();

        Usuario usuario = usuarioRepository.findByEmail(emailUsuario)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        // Filtramos usando el método del repositorio que creamos antes
        List<Reservacion> reservaciones = reservacionRepo.findByUsuario_IdUsuario(usuario.getIdUsuario());

        return ResponseEntity.ok(reservaciones);
    }

    @GetMapping("/hotel/{idHotel}")
    public ResponseEntity<List<Habitaciones>> getHabitacionesPorHotel(@PathVariable Integer idHotel) {
        // Asegúrate de tener este método en tu HabitacionRepository:
        // List<Habitacion> findByHotelId(Long idHotel); (o findByHotel_Id según tu
        // atributo)
        List<Habitaciones> habitaciones = habitacionesRepo.findByHotelId(idHotel);
        return ResponseEntity.ok(habitaciones);
    }

    // 1. ¿Qué habitaciones están disponibles en un hotel en específico?
    @GetMapping("/habitaciones-disponibles/{idHotel}")
    public ResponseEntity<List<Habitaciones>> habitacionesHotelEspecifico(@PathVariable Integer idHotel) {
        List<Habitaciones> habitaciones = habitacionesRepo.findByHotelIdAndEstado(idHotel, "Disponible");
        return ResponseEntity.ok(habitaciones);
    }

    // 2. ¿Cuál es el precio de las habitaciones para n personas?
    @GetMapping("/capacidad")
    public ResponseEntity<List<Tipos_Habitacion>> obtenerPorCapacidad(@RequestParam Integer personas) {
        List<Tipos_Habitacion> tipos = tiposHabitacionRepo.findByCapacidad(personas);
        return ResponseEntity.ok(tipos);
    }

    // 3. ¿Cuántas habitaciones hay por hotel?
    @GetMapping("/habitaciones-por-hotel")
    public ResponseEntity<Long> habitacionesPorHotel(@RequestParam Integer idHotel) {
        Long habitaciones = habitacionesRepo.countByHotelId(idHotel);
        return ResponseEntity.ok(habitaciones);
    }

    // 4. ¿Qué tipos de habitaciones existen?
    @GetMapping("/tipos-habitaciones")
    public ResponseEntity<List<Tipos_Habitacion>> tiposHabitacion() {
        List<Tipos_Habitacion> tipos = tiposHabitacionRepo.findAll(Sort.by("nombre"));
        return ResponseEntity.ok(tipos);
    }

    // 5. ¿Cuántas habitaciones están en mantenimiento?
    @GetMapping("/habitaciones-mantenimiento")
    public ResponseEntity<Long> mantenimiento() {
        Long mantenimiento = habitacionesRepo.countByEstado("Mantenimiento");
        return ResponseEntity.ok(mantenimiento);
    }

    // 6. ¿Cuál es el precio promedio de las habitaciones?
    @GetMapping("/precio-promedio")
    public ResponseEntity<Double> precioPromedio() {
        Double promedio = tiposHabitacionRepo.obtenerPrecioPromedio();
        return ResponseEntity.ok(promedio);
    }

    // 7. ¿Qué habitaciones tiene capacidad para 4 huéspedes?
    @GetMapping("/capacidad-4-huespedes")
    public ResponseEntity<List<Tipos_Habitacion>> capacidad4() {
        List<Tipos_Habitacion> capacidad = tiposHabitacionRepo.findByCapacidad(4);
        return ResponseEntity.ok(capacidad);
    }

    // 8. ¿Hay habitaciones disponibles en un hotel en un piso en particular?
    @GetMapping("/habitaciones/disponibles-piso")
    public ResponseEntity<List<Habitaciones>> obtenerDisponiblesPorPiso(
            @RequestParam Integer idHotel,
            @RequestParam Integer piso) {
        List<Habitaciones> resultado = habitacionesRepo.findByHotelIdAndPisoAndEstado(idHotel, piso, "Disponible");
        return ResponseEntity.ok(resultado);
    }

    // 9. ¿Qué habitaciones en un hotel NO se encuentran disponibles actualmente?
    @GetMapping("/habitaciones/no-disponibles")
    public ResponseEntity<List<Habitaciones>> obtenerNoDisponiblesPorHotel(@RequestParam Integer idHotel) {
        List<Habitaciones> resultado = habitacionesRepo.findByHotelIdAndEstadoNot(idHotel, "Disponible");
        return ResponseEntity.ok(resultado);
    }

    // 10. ¿Existen habitaciones en los pisos superiores al piso N?
    @GetMapping("/habitaciones/pisos-superiores")
    public ResponseEntity<List<Habitaciones>> obtenerHabitacionesPisosSuperiores(@RequestParam Integer piso) {
        List<Habitaciones> resultado = habitacionesRepo.findByPisoGreaterThanEqualAndEstado(piso, "Disponible");
        return ResponseEntity.ok(resultado);
    }

    // 11. ¿Qué habitaciones están disponibles en la planta baja?
    @GetMapping("/habitaciones/planta-baja")
    public ResponseEntity<List<Habitaciones>> obtenerHabitacionesPlantaBaja() {
        List<Habitaciones> resultado = habitacionesRepo.findByPisoAndEstado(1, "Disponible");
        return ResponseEntity.ok(resultado);
    }

    // 12. ¿Qué habitaciones de un hotel están disponibles en un rango de pisos?
    @GetMapping("/habitaciones/rango-pisos")
    public ResponseEntity<List<Habitaciones>> obtenerHabitacionesPorRangoPisos(
            @RequestParam Integer idHotel,
            @RequestParam Integer pisoMin,
            @RequestParam Integer pisoMax) {
        List<Habitaciones> resultado = habitacionesRepo.findByHotelIdAndPisoBetweenAndEstado(idHotel, pisoMin, pisoMax,
                "Disponible");
        return ResponseEntity.ok(resultado);
    }

    // 13. ¿Qué habitaciones disponibles en un hotel cuestan menos de cierta
    // cantidad?
    @GetMapping("/habitaciones/precio-maximo-hotel")
    public ResponseEntity<List<Habitaciones>> obtenerHabitacionesBaratasPorHotel(
            @RequestParam Integer idHotel,
            @RequestParam Double precio) {
        List<Habitaciones> resultado = habitacionesRepo
                .findByHotelIdAndEstadoAndTipoHabitacionPrecioBaseLessThanEqual(idHotel, "Disponible", precio);
        return ResponseEntity.ok(resultado);
    }

    // 14. ¿Existen habitaciones familiares (capacidad >= 4) disponibles en un hotel
    // específico?
    @GetMapping("/habitaciones/familiares-disponibles")
    public ResponseEntity<List<Habitaciones>> obtenerHabitacionesFamiliaresDisponibles(
            @RequestParam Integer idHotel,
            @RequestParam(defaultValue = "4") Integer capacidad) {
        List<Habitaciones> resultado = habitacionesRepo
                .findByHotelIdAndEstadoAndTipoHabitacionCapacidadGreaterThanEqual(idHotel, "Disponible", capacidad);
        return ResponseEntity.ok(resultado);
    }

    // 15. Quiero ver las opciones disponibles en Cancún para 2 personas con su
    // precio y hotel
    @GetMapping("/habitaciones/busqueda-ciudad-capacidad")
    public ResponseEntity<List<Habitaciones>> obtenerDisponiblesPorCiudadYCapacidad(
            @RequestParam String ciudad,
            @RequestParam Integer capacidad) {
        List<Habitaciones> resultado = habitacionesRepo
                .findByHotelCiudadIgnoreCaseAndTipoHabitacionCapacidadAndEstado(ciudad, capacidad, "Disponible");
        return ResponseEntity.ok(resultado);
    }

    // 16. Muestra las habitaciones Suite en hoteles activos que no superen los
    // $2,000 por noche
    @GetMapping("/habitaciones/suites-economicas")
    public ResponseEntity<List<Habitaciones>> obtenerSuitesEconomicas(
            @RequestParam(defaultValue = "Suite") String tipoNombre,
            @RequestParam Double precioMax) {
        List<Habitaciones> resultado = habitacionesRepo
                .findByTipoHabitacionNombreContainingIgnoreCaseAndHotelActivoTrueAndTipoHabitacionPrecioBaseLessThanEqual(
                        tipoNombre, precioMax);
        return ResponseEntity.ok(resultado);
    }

    // 17. ¿Qué habitaciones para familias (4+ personas) están disponibles en pisos
    // bajos (piso 1 o 2)?
    @GetMapping("/habitaciones/familiares-pisos-bajos")
    public ResponseEntity<List<Habitaciones>> obtenerFamiliaresPisosBajos(
            @RequestParam(defaultValue = "4") Integer capacidadMin,
            @RequestParam(defaultValue = "2") Integer pisoMax) {
        List<Habitaciones> resultado = habitacionesRepo
                .findByTipoHabitacionCapacidadGreaterThanEqualAndPisoLessThanEqualAndEstado(capacidadMin, pisoMax,
                        "Disponible");
        return ResponseEntity.ok(resultado);
    }

    // 18. ¿Cuáles son las habitaciones de un hotel específico ordenadas de la más
    // barata a la más cara?
    @GetMapping("/habitaciones/ordenadas-precio")
    public ResponseEntity<List<Habitaciones>> obtenerHabitacionesOrdenadasPorPrecio(@RequestParam Integer idHotel) {
        List<Habitaciones> resultado = habitacionesRepo.findByHotelIdOrderByTipoHabitacionPrecioBaseAsc(idHotel);
        return ResponseEntity.ok(resultado);
    }

    // 19. ¿Qué habitaciones están en mantenimiento en hoteles de una ciudad
    // específica?
    @GetMapping("/habitaciones/mantenimiento-ciudad")
    public ResponseEntity<List<Habitaciones>> obtenerHabitacionesMantenimientoPorCiudad(@RequestParam String ciudad) {
        List<Habitaciones> resultado = habitacionesRepo.findByHotelCiudadIgnoreCaseAndEstado(ciudad, "Mantenimiento");
        return ResponseEntity.ok(resultado);
    }

    // 20. ¿Existe alguna habitación disponible con precio mayor a $3,000 en todo el
    // sistema?
    @GetMapping("/habitaciones/existe-alta-gama")
    public ResponseEntity<Long> existeHabitacionAltaGama(@RequestParam Double precio) {
        Long existe = habitacionesRepo.countByEstadoAndTipoHabitacionPrecioBaseGreaterThan("Disponible", precio);
        return ResponseEntity.ok(existe);
    }

    // 21. ¿Cuántas habitaciones disponibles de tipo 'Doble' tiene un hotel en
    // específico?
    @GetMapping("/habitaciones/conteo-tipo")
    public ResponseEntity<Long> contarHabitacionesDisponiblesPorTipo(
            @RequestParam Integer idHotel,
            @RequestParam String nombreTipo) {
        Long conteo = habitacionesRepo.countByHotelIdAndTipoHabitacionNombreIgnoreCaseAndEstado(idHotel, nombreTipo,
                "Disponible");
        return ResponseEntity.ok(conteo);
    }

    // 22. ¿Qué habitaciones están ocupadas en el último piso de un hotel?
    @GetMapping("/habitaciones/ocupadas-piso")
    public ResponseEntity<List<Habitaciones>> obtenerHabitacionesOcupadasPorPiso(
            @RequestParam Integer idHotel,
            @RequestParam Integer piso) {
        List<Habitaciones> resultado = habitacionesRepo.findByHotelIdAndPisoAndEstado(idHotel, piso, "Ocupada");
        return ResponseEntity.ok(resultado);
    }

    // 23. Muestra todas las habitaciones cuyo precio esté entre $1,200 y $2,500 en
    // un hotel específico
    @GetMapping("/habitaciones/rango-precio-hotel")
    public ResponseEntity<List<Habitaciones>> obtenerHabitacionesPorRangoPrecio(
            @RequestParam Integer idHotel,
            @RequestParam Double precioMin,
            @RequestParam Double precioMax) {
        List<Habitaciones> resultado = habitacionesRepo.findByHotelIdAndTipoHabitacionPrecioBaseBetween(idHotel,
                precioMin, precioMax);
        return ResponseEntity.ok(resultado);
    }

    // 24. ¿Cuál es la habitación disponible con mayor capacidad en una ciudad
    // determinada?
    @GetMapping("/habitaciones/mayor-capacidad-ciudad")
    public ResponseEntity<List<Habitaciones>> obtenerMayorCapacidadPorCiudad(@RequestParam String ciudad) {
        List<Habitaciones> resultado = habitacionesRepo
                .findByHotelCiudadIgnoreCaseAndEstadoOrderByTipoHabitacionCapacidadDesc(ciudad, "Disponible");
        return ResponseEntity.ok(resultado);
    }

    // 25. ¿Qué tipos de habitación cuestan menos de cierta cantidad por noche
    @GetMapping("/tipos-habitacion/precio-maximo")
    public ResponseEntity<List<Tipos_Habitacion>> obtenerTiposPorPrecioMaximo(@RequestParam Double precioMax) {
        List<Tipos_Habitacion> resultado = tiposHabitacionRepo.findByPrecioBaseLessThanEqual(precioMax);
        return ResponseEntity.ok(resultado);
    }

    // 26. ¿Cuál es la habitación más barata?
    @GetMapping("/tipos-habitacion/mas-barata")
    public ResponseEntity<List<Tipos_Habitacion>> obtenerTipoMasBarato() {
        List<Tipos_Habitacion> resultado = tiposHabitacionRepo.findFirstByOrderByPrecioBaseAsc();
        return ResponseEntity.ok(resultado);
    }

    // 27. ¿Cuál es la habitación más cara?
    @GetMapping("/tipos-habitacion/mas-cara")
    public ResponseEntity<List<Tipos_Habitacion>> obtenerTipoMasCaro() {
        List<Tipos_Habitacion> resultado = tiposHabitacionRepo.findFirstByOrderByPrecioBaseDesc();
        return ResponseEntity.ok(resultado);
    }

    // 28. ¿Qué tipo de habitación tiene un precio base superior a $2500?
    @GetMapping("/tipos-habitacion/precio-superior")
    public ResponseEntity<List<Tipos_Habitacion>> obtenerTiposPrecioSuperior(@RequestParam Double precio) {
        List<Tipos_Habitacion> resultado = tiposHabitacionRepo.findByPrecioBaseGreaterThan(precio);
        return ResponseEntity.ok(resultado);
    }

    // 29. ¿Qué tipos de habitación con capacidad para 4 personas están en un rango
    // de precio económico?
    @GetMapping("/tipos-habitacion/capacidad-precio")
    public ResponseEntity<List<Tipos_Habitacion>> obtenerTiposPorCapacidadYPrecioMaximo(
            @RequestParam Integer capacidad,
            @RequestParam Double precioMax) {
        List<Tipos_Habitacion> resultado = tiposHabitacionRepo.findByCapacidadAndPrecioBaseLessThanEqual(capacidad,
                precioMax);
        return ResponseEntity.ok(resultado);
    }

    // 30. ¿Qué opciones en una ciudad tienen habitaciones disponibles para 4
    // personas?
    @GetMapping("/hoteles/con-disponibilidad-familiar")
    public ResponseEntity<List<Habitaciones>> obtenerConDisponibilidadFamiliar(
            @RequestParam String ciudad,
            @RequestParam(defaultValue = "4") Integer capacidad) {
        List<Habitaciones> resultado = habitacionesRepo
                .findByHotelCiudadIgnoreCaseAndEstadoAndTipoHabitacionCapacidadGreaterThanEqual(ciudad, "Disponible",
                        capacidad);
        return ResponseEntity.ok(resultado);
    }

    // 31. ¿Qué opciones con habitaciones tipo Suite en hoteles activos no superan X
    // precio?
    @GetMapping("/hoteles/con-suite-economica")
    public ResponseEntity<List<Habitaciones>> obtenerConSuiteEconomica(
            @RequestParam(defaultValue = "Suite") String nombreTipo,
            @RequestParam Double precioMax) {
        List<Habitaciones> resultado = habitacionesRepo
                .findByHotelActivoTrueAndTipoHabitacionNombreContainingIgnoreCaseAndTipoHabitacionPrecioBaseLessThanEqual(
                        nombreTipo, precioMax);
        return ResponseEntity.ok(resultado);
    }

    // 32. ¿Existe algún hotel activo en una ciudad con habitaciones disponibles en
    // un rango de precio?
    @GetMapping("/hoteles/existe-opcion-presupuesto")
    public ResponseEntity<List<Habitaciones>> existeOpcionPresupuesto(
            @RequestParam String ciudad,
            @RequestParam Double precioMin,
            @RequestParam Double precioMax) {
        List<Habitaciones> existe = habitacionesRepo
                .findByHotelActivoTrueAndHotelCiudadIgnoreCaseAndEstadoAndTipoHabitacionPrecioBaseBetween(ciudad,
                        "Disponible", precioMin, precioMax);
        return ResponseEntity.ok(existe);
    }

    // 33. ¿Qué habitaciones de una cadena u hotel específico están disponibles para
    // 1 persona?
    @GetMapping("/hoteles/cadena-disponibilidad-individual")
    public ResponseEntity<List<Habitaciones>> obtenerDisponibilidadIndividualPorCadena(
            @RequestParam String nombreHotel,
            @RequestParam(defaultValue = "1") Integer capacidad) {
        List<Habitaciones> resultado = habitacionesRepo
                .findByHotelNameContainingIgnoreCaseAndEstadoAndTipoHabitacionCapacidad(nombreHotel, "Disponible",
                        capacidad);
        return ResponseEntity.ok(resultado);
    }

}