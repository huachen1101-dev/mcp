package com.example.mcp.server.controller;

import com.example.mcp.server.model.ClientRegistrationRequest;
import com.example.mcp.server.model.ClientRegistrationResponse;
import com.example.mcp.server.service.ClientRegistrationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/register")
public class ClientRegistrationController {

    private final ClientRegistrationService registrationService;

    public ClientRegistrationController(ClientRegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ClientRegistrationResponse> registerClient(@Valid @RequestBody ClientRegistrationRequest request) {
        try {
            ClientRegistrationResponse response = registrationService.registerClient(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
    }

}

