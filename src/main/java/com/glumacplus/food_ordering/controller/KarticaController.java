package com.glumacplus.food_ordering.controller;

import com.glumacplus.food_ordering.config.KarticaPravila;
import com.glumacplus.food_ordering.dto.KarticaPregledDto;
import com.glumacplus.food_ordering.dto.KarticaViewDto;
import com.glumacplus.food_ordering.dto.PecatiGostaDto;
import com.glumacplus.food_ordering.dto.PecatiIspravkaDto;
import com.glumacplus.food_ordering.service.KarticaService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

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

    /** Kako kartica radi u periodu, za admin panel. */
    @GetMapping("/pregled")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<KarticaPregledDto> pregled(
            @RequestParam("od") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate od,
            @RequestParam("do") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate doDatuma
    ) {
        return ResponseEntity.ok(service.pregled(od, doDatuma));
    }

    /** Slobodni pečati svih gostiju, jednim upitom, za spisak korisnika. */
    @GetMapping("/gosti")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<PecatiGostaDto>> pecatiGostiju() {
        return ResponseEntity.ok(service.pecatiGostiju());
    }

    @PatchMapping("/gosti/{korisnikId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PecatiGostaDto> ispraviPecate(
            @PathVariable Long korisnikId, @RequestBody @Valid PecatiIspravkaDto dto) {
        return ResponseEntity.ok(service.ispraviPecate(korisnikId, dto.promena()));
    }
}
