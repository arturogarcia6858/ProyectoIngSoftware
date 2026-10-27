package com.proyecto_ing_software.proyecto.dto;

import lombok.Data;

@Data
public class LoginRequest {
    private String email;
    private String password;
}