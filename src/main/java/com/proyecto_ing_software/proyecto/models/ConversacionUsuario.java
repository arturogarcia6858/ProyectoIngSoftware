package com.proyecto_ing_software.proyecto.models;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "conversacion_usuario")
public class ConversacionUsuario {

    @Id
    @Column(name = "conversation_id", length = 36)
    private String conversationId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    private String titulo;

    @Column(name = "fecha_creacion", updatable = false)
    private LocalDateTime fechaCreacion;

    // Constructores, Getters y Setters
    public ConversacionUsuario() {
    }

    public ConversacionUsuario(String conversationId, Usuario usuario, String titulo) {
        this.conversationId = conversationId;
        this.usuario = usuario;
        this.titulo = titulo;
        this.fechaCreacion = LocalDateTime.now();
    }
}