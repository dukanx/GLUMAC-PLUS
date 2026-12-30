package com.glumacplus.food_ordering.controller;

import com.glumacplus.food_ordering.config.KarticaPravila;
import com.glumacplus.food_ordering.dto.KarticaViewDto;
import com.glumacplus.food_ordering.service.KarticaService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/kartica")
@CrossOrigin
public class KarticaController {

    private final KarticaService service;

    public KarticaController(KarticaService service) {
        this.service = service;
    }

    /** Pravila su javna: stranica o kartici ih prikazuje i gostu bez naloga. */
    @GetMapping("/pravila")
    public ResponseEntity<KarticaPravila> pravila() {
        return ResponseEntity.ok(service.pravila());
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<KarticaViewDto> mojaKartica() {
        return ResponseEntity.ok(service.mojaKartica());
    }
}
