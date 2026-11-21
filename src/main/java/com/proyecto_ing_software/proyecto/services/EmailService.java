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
        String urlVerificacion = "https://proyectoingsoftware-production-63c69a0b.up.railway.app/api/auth/verificar?token=" + token;

        try {
            MimeMessage mensaje = mailSender.createMimeMessage();
            // El 'true' indica que el mensaje soporta múltiples partes (multipart)
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, true, "UTF-8");

            helper.setTo(paraEmail);
            helper.setSubject("Verificación de Cuenta - POSADAS DEL SOL Hotel");

            // Diseño del correo en HTML con el botón usando tu paleta de colores
            String contenidoHtml = "<div style='font-family: Arial, sans-serif; color: #263336; text-align: center; padding: 20px;'>"
                    + "<h2 style='color: #506266;'>¡Bienvenido a POSADAS DEL SOL!</h2>"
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

    public void enviarCorreoPromocionVip(String paraEmail, String nombreHuesped, String codigoCupon,
            Integer porcentajeDescuento, String mensajePersonalizado) {
        try {
            MimeMessage mensaje = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, true, "UTF-8");

            helper.setTo(paraEmail);
            helper.setSubject("Beneficio Exclusivo para Huésped Distinguido - Grand Aurora / Posadas del Sol");

            String contenidoHtml = "<div style='font-family: Arial, sans-serif; color: #263336; padding: 24px; max-width: 600px; margin: 0 auto; background-color: #FAF8F5; border: 1px solid #BCC499; border-radius: 16px;'>"
                    + "<div style='text-align: center; margin-bottom: 20px;'>"
                    + "<span style='display: inline-block; padding: 5px 14px; background-color: #F5DD9D; color: #506266; border-radius: 999px; font-size: 12px; font-weight: bold; text-transform: uppercase;'>Reconocimiento de Lealtad VIP</span>"
                    + "<h2 style='color: #506266; margin: 12px 0 6px 0;'>¡Hola, " + nombreHuesped + "!</h2>"
                    + "<p style='font-size: 15px; color: #506266; line-height: 1.5;'>" + mensajePersonalizado + "</p>"
                    + "</div>"

                    + "<table style='width: 100%; border-collapse: collapse; margin: 20px 0; border: 2px dashed #506266; background-color: #FFFFFF;'>"
                    + "<tr>"
                    + "<td style='padding: 18px; text-align: center;'>"
                    + "<div style='font-size: 13px; color: #7B8F8A; text-transform: uppercase; font-weight: bold;'>Tu Código de Beneficio Preferencial</div>"
                    + "<div style='font-size: 26px; font-weight: 800; color: #506266; letter-spacing: 3px; margin: 8px 0;'>"
                    + codigoCupon + "</div>"
                    + "<div style='display: inline-block; padding: 6px 16px; background-color: #506266; color: #F5DD9D; border-radius: 8px; font-weight: bold; font-size: 15px;'>"
                    + porcentajeDescuento + "% DE DESCUENTO EN TU PRÓXIMA ESTANCIA"
                    + "</div>"
                    + "</td>"
                    + "</tr>"
                    + "</table>"

                    + "<div style='text-align: center; margin-top: 24px;'>"
                    + "<a href='https://proyectoingsoftware-production-63c69a0b.up.railway.app/login' style='display: inline-block; padding: 12px 26px; background-color: #506266; color: #F5DD9D; text-decoration: none; border-radius: 10px; font-weight: bold; font-size: 15px;'>Reservar en el Portal Oficial</a>"
                    + "</div>"

                    + "<div style='text-align: center; margin-top: 25px; border-top: 1px solid rgba(123, 143, 138, 0.3); padding-top: 15px;'>"
                    + "<p style='font-size: 12px; color: #7B8F8A; margin: 0;'>Presenta este código en recepción o menciónalo a nuestro asistente virtual Luchito IA.</p>"
                    + "</div>"
                    + "</div>";

            helper.setText(contenidoHtml, true);
            mailSender.send(mensaje);
        } catch (MessagingException e) {
            throw new RuntimeException("Error al enviar el correo de promoción VIP", e);
        }
    }

    public void enviarCorreoConfirmacion(String toEmail, Reservacion reservacion) {
        try {
            MimeMessage mensaje = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, true, "UTF-8");
            helper.setTo(toEmail);
            helper.setSubject("Confirmación de reservación - POSADAS DEL SOL Hotel");

            // Asegúrate de importar java.text.DecimalFormat si quieres formatear los
            // precios
            // DecimalFormat df = new DecimalFormat("#,##0.00");

            String contenidoHtml = "<div style='font-family: Arial, sans-serif; color: #263336; padding: 20px; max-width: 600px; margin: 0 auto;'>"
                    + "<div style='text-align: center; margin-bottom: 20px;'>"
                    + "<h2 style='color: #506266; margin-bottom: 5px;'>¡Reservación Confirmada!</h2>"
                    + "<p style='font-size: 16px; color: #7B8F8A;'>Gracias por elegir POSADAS DEL SOL, <strong>"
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

    public void enviarCorreoRecuperacion(String paraEmail, String token) {
        String urlRecuperacion = "https://proyectoingsoftware-production-63c69a0b.up.railway.app/reset-password?token=" + token;

        System.out.println("Hola, cambiar contraseña \n");

        try {
            MimeMessage mensaje = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, true, "UTF-8");

            helper.setTo(paraEmail);
            helper.setSubject("Recuperación de Contraseña - POSADAS DEL SOL");

            String contenidoHtml = "<div style='font-family: Arial, sans-serif; color: #263336; text-align: center; padding: 20px;'>"
                    + "<h2 style='color: #506266;'>Recuperación de Contraseña</h2>"
                    + "<p>Hemos recibido una solicitud para restablecer tu contraseña. Haz clic en el botón de abajo para crear una nueva:</p>"
                    + "<br>"
                    + "<a href='" + urlRecuperacion + "' style='"
                    + "display: inline-block; padding: 12px 24px; background-color: #7B8F8A; color: #FDFDFD; "
                    + "text-decoration: none; border-radius: 10px; font-weight: bold; font-size: 16px;"
                    + "'>Restablecer Contraseña</a>"
                    + "<br><br>"
                    + "<p style='font-size: 12px; color: #7B8F8A;'>Si no solicitaste este cambio, puedes ignorar este correo.</p>"
                    + "</div>";

            helper.setText(contenidoHtml, true);
            mailSender.send(mensaje);

        } catch (MessagingException e) {
            throw new RuntimeException("Error al enviar el correo de recuperación", e);
        }
    }
}
