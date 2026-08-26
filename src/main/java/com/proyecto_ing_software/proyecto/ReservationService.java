package com.proyecto_ing_software.proyecto;

import com.proyecto_ing_software.proyecto.Reservacion;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;

@Service
public class ReservationService {
    private List<Reservacion> reservations = new ArrayList<>();
    private int folioCounter = 713; // Inicia en HP-713 como tu prototipo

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
            // Es nueva, le asignamos folio
            reservation.setFolio("HP-" + (folioCounter++));
            reservations.add(reservation);
        } else {
            // Es actualización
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