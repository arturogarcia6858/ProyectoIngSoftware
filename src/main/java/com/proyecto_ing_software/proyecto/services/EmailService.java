package com.proyecto_ing_software.proyecto.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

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
}