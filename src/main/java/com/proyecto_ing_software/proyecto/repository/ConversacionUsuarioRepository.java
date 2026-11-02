package com.proyecto_ing_software.proyecto.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.proyecto_ing_software.proyecto.models.ConversacionUsuario;

public interface ConversacionUsuarioRepository extends JpaRepository<ConversacionUsuario, String> {
    // Obtiene solo los chats del usuario logueado, ordenados del más reciente al
    // más antiguo
    List<ConversacionUsuario> findByUsuarioEmailOrderByFechaCreacionDesc(String email);

    // Verifica que un chat realmente le pertenezca a ese usuario por seguridad
    boolean existsByConversationIdAndUsuarioEmail(String conversationId, String email);

    List<ConversacionUsuario> findByConversationId(String id);

}