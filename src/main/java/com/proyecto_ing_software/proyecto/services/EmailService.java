package com.proyecto_ing_software.proyecto.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    public void enviarCorreoVerificacion(String paraEmail, String token) {
        String urlVerificacion = "http://localhost:8080/api/auth/verificar?token=" + token;

        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setTo(paraEmail);
        mensaje.setSubject("Verificación de Cuenta - Sistema Hotelero");
        mensaje.setText("¡Gracias por registrarte!\n\nHaz clic en el siguiente enlace para activar tu cuenta:\n"
                + urlVerificacion);

        mailSender.send(mensaje);
    }
}