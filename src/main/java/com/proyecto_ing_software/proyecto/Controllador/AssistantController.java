package com.proyecto_ing_software.proyecto.Controllador;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.proyecto_ing_software.proyecto.config.ClientResolver;

import jakarta.validation.constraints.NotBlank;

@RestController
@RequestMapping("/api/hoteles")
public class AssistantController {
    private final ClientResolver clientResolver;
    public AssistantController(ClientResolver clientResolver){
        this.clientResolver = clientResolver;
    }

    public record ChatRequest(
            @NotBlank String prompt,
            @NotBlank String model
    ) {}

    @PostMapping("/chat")
    public ResponseEntity<String> chatConAsistente(@RequestBody ChatRequest request) {
        String respuesta = clientResolver.resolve(request.model())
                .prompt(request.prompt())
                .call()
                .content();

        return ResponseEntity.ok(respuesta);
    }
}
