package com.proyecto_ing_software.proyecto.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import com.proyecto_ing_software.proyecto.models.Reservacion;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    public void enviarCorreoVerificacion(String paraEmail, String token) {
        String urlVerificacion = "http://localhost:8081/api/auth/verificar?token=" + token;

        try {
            MimeMessage mensaje = mailSender.createMimeMessage();
            // El 'true' indica que el mensaje soporta múltiples partes (multipart)
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, true, "UTF-8");

            helper.setTo(paraEmail);
            helper.setSubject("Verificación de Cuenta - Grand Aurora Hotel");

            // Diseño del correo en HTML con el botón usando tu paleta de colores
            String contenidoHtml = "<div style='font-family: Arial, sans-serif; color: #263336; text-align: center; padding: 20px;'>"
                    + "<h2 style='color: #506266;'>¡Bienvenido a Grand Aurora!</h2>"
                    + "<p>Gracias por registrarte. Para activar tu cuenta y comenzar a gestionar tus reservaciones, haz clic en el siguiente botón:</p>"
                    + "<br>"
                    + "<a href='" + urlVerificacion + "' style='"
                    + "display: inline-block; "
                    + "padding: 12px 24px; "
                    + "background-color: #506266; "
                    + "color: #F5DD9D; "
                    + "text-decoration: none; "
                    + "border-radius: 10px; "
                    + "font-weight: bold; "
                    + "font-size: 16px;"
                    + "'>Verificar mi cuenta</a>"
                    + "<br><br>"
                    + "<p style='font-size: 12px; color: #7B8F8A;'>Si el botón no funciona, copia y pega este enlace en tu navegador:</p>"
                    + "<p style='font-size: 12px; word-break: break-all; color: #92A68A;'>" + urlVerificacion + "</p>"
                    + "</div>";

            // El segundo parámetro en 'true' le indica a Spring que el texto es HTML
            helper.setText(contenidoHtml, true);

            mailSender.send(mensaje);

        } catch (MessagingException e) {
            // Manejo de la excepción en caso de que falle la construcción del MimeMessage
            throw new RuntimeException("Error al enviar el correo de verificación", e);
        }
    }

    public void enviarCorreoConfirmacion(String toEmail, Reservacion reservacion) {
        try {
            MimeMessage mensaje = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, true, "UTF-8");
            helper.setTo(toEmail);
            helper.setSubject("Confirmación de reservación - Grand Aurora Hotel");

            // Asegúrate de importar java.text.DecimalFormat si quieres formatear los
            // precios
            // DecimalFormat df = new DecimalFormat("#,##0.00");

            String contenidoHtml = "<div style='font-family: Arial, sans-serif; color: #263336; padding: 20px; max-width: 600px; margin: 0 auto;'>"
                    + "<div style='text-align: center; margin-bottom: 20px;'>"
                    + "<h2 style='color: #506266; margin-bottom: 5px;'>¡Reservación Confirmada!</h2>"
                    + "<p style='font-size: 16px; color: #7B8F8A;'>Gracias por elegir Grand Aurora, <strong>"
                    + reservacion.getNombreHuesped() + "</strong>.</p>"
                    + "</div>"

                    // Inicio de la tabla
                    + "<table style='width: 100%; border-collapse: collapse; font-size: 15px; border: 1px solid #92A68A;'>"

                    // Folio
                    + "<tr>"
                    + "<td style='padding: 12px; border: 1px solid #92A68A; background-color: #F3EFE6; font-weight: bold; color: #506266; width: 40%;'>Folio de Confirmación</td>"
                    + "<td style='padding: 12px; border: 1px solid #92A68A; color: #263336; font-weight: bold;'>"
                    + reservacion.getFolio() + "</td>"
                    + "</tr>"

                    // Fechas y Noches
                    + "<tr>"
                    + "<td style='padding: 12px; border: 1px solid #92A68A; background-color: #F3EFE6; font-weight: bold; color: #506266;'>Check-in / Check-out</td>"
                    + "<td style='padding: 12px; border: 1px solid #92A68A; color: #263336;'>"
                    + reservacion.getFechaLlegada() + " al " + reservacion.getFechaSalida() + " ("
                    + reservacion.getNoches() + " noches)</td>"
                    + "</tr>"

                    // Hotel (Asumiendo que el objeto Hotel tiene un método getName() o getNombre())
                    + "<tr>"
                    + "<td style='padding: 12px; border: 1px solid #92A68A; background-color: #F3EFE6; font-weight: bold; color: #506266;'>Sucursal</td>"
                    + "<td style='padding: 12px; border: 1px solid #92A68A; color: #263336;'>"
                    + reservacion.getHotel().getName() + "</td>"
                    + "</tr>"

                    // Habitación (Asumiendo que el objeto Habitación tiene un getNombre() o
                    // getTipo())
                    + "<tr>"
                    + "<td style='padding: 12px; border: 1px solid #92A68A; background-color: #F3EFE6; font-weight: bold; color: #506266;'>Habitación</td>"
                    + "<td style='padding: 12px; border: 1px solid #92A68A; color: #263336;'>"
                    + reservacion.getHabitacion().getNumero() + "</td>"
                    + "</tr>"

                    // Ocupantes
                    + "<tr>"
                    + "<td style='padding: 12px; border: 1px solid #92A68A; background-color: #F3EFE6; font-weight: bold; color: #506266;'>Ocupantes</td>"
                    + "<td style='padding: 12px; border: 1px solid #92A68A; color: #263336;'>"
                    + reservacion.getAdultos() + " Adulto(s), " + reservacion.getNinos() + " Niño(s)</td>"
                    + "</tr>"

                    // Datos de Contacto
                    + "<tr>"
                    + "<td style='padding: 12px; border: 1px solid #92A68A; background-color: #F3EFE6; font-weight: bold; color: #506266;'>Teléfono de Contacto</td>"
                    + "<td style='padding: 12px; border: 1px solid #92A68A; color: #263336;'>"
                    + reservacion.getTelefonoHuesped() + "</td>"
                    + "</tr>";

            // Agregar peticiones especiales solo si no están vacías
            if (reservacion.getNotasPeticiones() != null && !reservacion.getNotasPeticiones().trim().isEmpty()) {
                contenidoHtml += "<tr>"
                        + "<td style='padding: 12px; border: 1px solid #92A68A; background-color: #F3EFE6; font-weight: bold; color: #506266;'>Peticiones Especiales</td>"
                        + "<td style='padding: 12px; border: 1px solid #92A68A; color: #263336;'>"
                        + reservacion.getNotasPeticiones() + "</td>"
                        + "</tr>";
            }

            // Agregar totales
            contenidoHtml += "<tr>"
                    + "<td style='padding: 12px; border: 1px solid #92A68A; background-color: #506266; color: #F5DD9D; font-weight: bold;'>Total de Reservación</td>"
                    + "<td style='padding: 12px; border: 1px solid #92A68A; background-color: #506266; color: #F5DD9D; font-weight: bold;'>$"
                    + String.format("%.2f", reservacion.getTotal()) + " MXN</td>"
                    + "</tr>"

                    + "<tr>"
                    + "<td style='padding: 12px; border: 1px solid #92A68A; background-color: #F3EFE6; font-weight: bold; color: #506266;'>Estatus y Saldo</td>"
                    + "<td style='padding: 12px; border: 1px solid #92A68A; color: #263336;'>"
                    + reservacion.getEstatusPago() + " (Pendiente: $"
                    + String.format("%.2f", reservacion.getPendiente()) + ")</td>"
                    + "</tr>"

                    + "</table>"

                    // Footer del correo
                    + "<div style='text-align: center; margin-top: 30px; border-top: 1px solid rgba(123, 143, 138, 0.3); padding-top: 20px;'>"
                    + "<p style='font-size: 13px; color: #7B8F8A;'>Si tienes alguna duda con tu reservación, ingresa a tu portal o consúltalo con nuestro asistente virtual.</p>"
                    + "</div>"
                    + "</div>";

            // El segundo parámetro en 'true' le indica a Spring que el texto es HTML
            helper.setText(contenidoHtml, true);

            mailSender.send(mensaje);
        } catch (Exception e) {
            throw new RuntimeException("Error al enviar el correo de verificación", e);
        }
    }
}