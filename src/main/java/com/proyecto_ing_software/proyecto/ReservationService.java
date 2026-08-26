package com.proyecto_ing_software.proyecto;

import com.proyecto_ing_software.proyecto.Reservacion;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;

@Service
public class ReservationService {
    private List<Reservacion> reservations = new ArrayList<>();
    private int folioCounter = 717;

    public ReservationService(){
        Reservacion arturo = new Reservacion("ICO-714", "Arturo García López",
                "7122479790", "agarcial043@alumno.uaemex.mx", "2026-08-01",
                "2026-08-03", 2, 4,2, "Sencilla", "", "101",
                "Pendiente", "Efectivo", "");

        Reservacion jhoshuan = new Reservacion("ICO-715", "Jhoshuan Elizalde Marcial",
                "5526859674", "jelizaldem045@alumno.uaemex.mx", "2026-09-01",
                "2026-09-05", 4, 5,0, "Doble", "", "202",
                "Pendiente", "Efectivo", "");

        Reservacion ana = new Reservacion("ICO-716", "Ana Laura Estanislao Lovera",
                "7121048596", "aestanislaol046@alumno.uaemex.mx", "2026-10-01",
                "2026-10-03", 2, 4,2, "Suite", "", "302",
                "Pendiente", "Efectivo", "");

        reservations.add(arturo);
        reservations.add(jhoshuan);
        reservations.add(ana);
    }

    public List<Reservacion> getAll() {
        return reservations;
    }

    public Reservacion getByFolio(String folio) {

        return reservations.stream()
                .filter(r -> r.getFolio().equals(folio))
                .findFirst()
                .orElse(null);
    }

    public void saveOrUpdate(Reservacion reservation) {
        if (reservation.getFolio() == null || reservation.getFolio().isEmpty()) {
            reservation.setFolio("ICO-" + (folioCounter++));
            reservations.add(reservation);
            //System.out.println(reservation.toString());
        } else {
            Reservacion existing = getByFolio(reservation.getFolio());
            if (existing != null) {
                int index = reservations.indexOf(existing);
                reservations.set(index, reservation);
            }
        }
    }

    public void delete(String folio) {
        reservations.removeIf(r -> r.getFolio().equals(folio));
    }
}