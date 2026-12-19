package com.glumacplus.food_ordering.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // 1. ResponseStatusException  (bacaju servisi: NOT_FOUND, BAD_REQUEST...)
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiError> handleResponseStatus(
            ResponseStatusException ex,
            HttpServletRequest request) {

        ApiError error = new ApiError(
                ex.getStatusCode().value(),
                ex.getReason() != null ? ex.getReason() : ex.getMessage(),
                request.getRequestURI()
        );
        return ResponseEntity.status(ex.getStatusCode()).body(error);
    }

    // 2. Bean Validation (@Valid) — vraća map greški po polju
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {

        Map<String, String> greske = new HashMap<>();
        for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
            greske.put(fe.getField(), fe.getDefaultMessage());
        }

        ApiError error = new ApiError(
                HttpStatus.BAD_REQUEST.value(),
                "Validacija nije prošla",
                request.getRequestURI(),
                greske
        );
        return ResponseEntity.badRequest().body(error);
    }

    /*
     * 2b. Loš zahtev na nivou parametara: obavezan query parametar nedostaje
     * (`?od=` bez `do`) ili se ne da pretvoriti u traženi tip (`?od=juce`).
     * Bez ovoga takav zahtev pada u opšti hvatač i vraća 500 — poruka koja
     * klijentu kaže „server je pukao" za grešku koju je sam napravio.
     */
    @ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiError> handleLosParametar(Exception ex, HttpServletRequest request) {
        String poruka = ex instanceof MissingServletRequestParameterException nedostaje
                ? "Nedostaje obavezan parametar '" + nedostaje.getParameterName() + "'."
                : "Parametar '" + ((MethodArgumentTypeMismatchException) ex).getName() + "' nije u očekivanom obliku.";

        return ResponseEntity.badRequest()
                .body(new ApiError(HttpStatus.BAD_REQUEST.value(), poruka, request.getRequestURI()));
    }

    /*
     * 2c. Telo zahteva se ne da pročitati: pokvaren JSON ili vrednost pogrešnog
     * tipa, npr. "kolicina": 0.5 u celobrojnom polju. I to je greška klijenta.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleNecitljivoTelo(HttpMessageNotReadableException ex, HttpServletRequest request) {
        return ResponseEntity.badRequest()
                .body(new ApiError(HttpStatus.BAD_REQUEST.value(),
                        "Zahtev nije u očekivanom obliku.", request.getRequestURI()));
    }

    // 3. Neautorizovan pristup (nema tokena / loš token)
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiError> handleAuth(
            AuthenticationException ex,
            HttpServletRequest request) {

        ApiError error = new ApiError(
                HttpStatus.UNAUTHORIZED.value(),
                "Niste autentifikovani",
                request.getRequestURI()
        );
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
    }

    // 4. Zabranjen pristup (nema uloge)
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleForbidden(
            AccessDeniedException ex,
            HttpServletRequest request) {

        ApiError error = new ApiError(
                HttpStatus.FORBIDDEN.value(),
                "Nemate pravo pristupa ovom resursu",
                request.getRequestURI()
        );
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
    }

    /**
     * Dva zahteva su istovremeno menjala isti red, a ovaj je zakasnio ({@code @Version}).
     * Ništa od njegove transakcije nije upisano, pa klijent treba da osveži prikaz.
     */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ApiError> handleIstovremenaIzmena(
            OptimisticLockingFailureException ex,
            HttpServletRequest request) {

        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiError(HttpStatus.CONFLICT.value(),
                        "Neko je ovo upravo promenio. Osveži prikaz i pokušaj ponovo.",
                        request.getRequestURI()));
    }

    // 5. Sve ostale neočekivane greške
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleGeneric(
            Exception ex,
            HttpServletRequest request) {

        // Ceo izuzetak kao poslednji argument, ne ex.getMessage(): samo tako se
        // u log upiše i stack trace, pa se vidi gde je puklo.
        log.error("Neočekivana greška na {} {}", request.getMethod(), request.getRequestURI(), ex);

        ApiError error = new ApiError(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "Došlo je do interne greške servera",
                request.getRequestURI()
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }

    // ApiError — standardni oblik JSON odgovora za sve greške
    public record ApiError(
            long timestamp,
            int status,
            String message,
            String path,
            Map<String, String> errors
    ) {
        // Konstruktor bez mape grešaka (za većinu slučajeva)
        public ApiError(int status, String message, String path) {
            this(Instant.now().toEpochMilli(), status, message, path, null);
        }

        // Konstruktor sa mapom grešaka (za validacione greške)
        public ApiError(int status, String message, String path, Map<String, String> errors) {
            this(Instant.now().toEpochMilli(), status, message, path, errors);
        }
    }
}
