package com.proyecto_ing_software.proyecto.Controllador;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.proyecto_ing_software.proyecto.models.CuponDescuento;
import com.proyecto_ing_software.proyecto.repository.CuponDescuentoRepository;

@RestController
@RequestMapping("/api/cupones")
public class CuponController {

    @Autowired
    private CuponDescuentoRepository cuponRepo;

    @GetMapping("/validar")
    public ResponseEntity<Map<String, Object>> validarCupon(
            @RequestParam String codigo,
            @RequestParam(required = false) String correo) {

        Map<String, Object> resp = new HashMap<>();
        Optional<CuponDescuento> opt = cuponRepo.findByCodigoIgnoreCase(codigo.trim());

        if (opt.isEmpty()) {
            resp.put("valido", false);
            resp.put("mensaje", "El código de cupón no existe.");
            return ResponseEntity.ok(resp);
        }

        CuponDescuento cupon = opt.get();

        if (Boolean.TRUE.equals(cupon.getUsado())) {
            resp.put("valido", false);
            resp.put("mensaje", "Este cupón ya fue canjeado anteriormente.");
            return ResponseEntity.ok(resp);
        }

        if (cupon.getFechaExpiracion() != null && cupon.getFechaExpiracion().isBefore(LocalDate.now())) {
            resp.put("valido", false);
            resp.put("mensaje", "Este cupón ha expirado.");
            return ResponseEntity.ok(resp);
        }

        if (cupon.getCorreoAsociado() != null && !cupon.getCorreoAsociado().isBlank()
                && correo != null && !correo.isBlank()
                && !cupon.getCorreoAsociado().equalsIgnoreCase(correo.trim())) {
            resp.put("valido", false);
            resp.put("mensaje", "Este cupón es exclusivo para otro correo electrónico.");
            return ResponseEntity.ok(resp);
        }

        resp.put("valido", true);
        resp.put("codigo", cupon.getCodigo());
        resp.put("porcentaje", cupon.getPorcentajeDescuento());
        resp.put("mensaje", "¡Cupón aplicado! -" + cupon.getPorcentajeDescuento() + "% de descuento.");
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/canjear")
    public ResponseEntity<Void> marcarCanjeado(
            @RequestParam String codigo,
            @RequestParam(required = false) String folio) {

        cuponRepo.findByCodigoIgnoreCase(codigo.trim()).ifPresent(cupon -> {
            cupon.setUsado(true);
            if (folio != null && !folio.isBlank()) {
                cupon.setFolioReservacionCanjeada(folio.trim());
            }
            cuponRepo.save(cupon);
        });
        return ResponseEntity.ok().build();
    }
}