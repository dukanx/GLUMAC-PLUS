package com.glumacplus.food_ordering.config;

import com.glumacplus.food_ordering.model.Korisnik;
import com.glumacplus.food_ordering.model.Uloga;
import com.glumacplus.food_ordering.repository.KorisnikRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminBootstrapTest {

    @Mock
    KorisnikRepository korisnikRepository;

    @Mock
    PasswordEncoder passwordEncoder;

    private AdminBootstrap bootstrap(String email, String lozinka) {
        return new AdminBootstrap(korisnikRepository, passwordEncoder, email, lozinka);
    }

    @Test
    void testBezPromenljivihNeRadiNista() {
        bootstrap("", "").run(null);

        verifyNoInteractions(korisnikRepository);
    }

    @Test
    void testPraviAdminaKadNijedanNePostoji() {
        when(korisnikRepository.existsByUloga(Uloga.ADMIN)).thenReturn(false);
        when(korisnikRepository.existsByEmail("vlasnik@glumac.rs")).thenReturn(false);
        when(passwordEncoder.encode("dugacka-lozinka-123")).thenReturn("hash");

        bootstrap(" vlasnik@glumac.rs ", "dugacka-lozinka-123").run(null);

        ArgumentCaptor<Korisnik> sacuvan = ArgumentCaptor.forClass(Korisnik.class);
        verify(korisnikRepository).save(sacuvan.capture());
        assertEquals("vlasnik@glumac.rs", sacuvan.getValue().getEmail());
        assertEquals(Uloga.ADMIN, sacuvan.getValue().getUloga());
        assertEquals("hash", sacuvan.getValue().getLozinka(), "čuva se hash, ne lozinka");
    }

    @Test
    void testAdminVecPostojiNistaSeNePravi() {
        when(korisnikRepository.existsByUloga(Uloga.ADMIN)).thenReturn(true);

        bootstrap("vlasnik@glumac.rs", "dugacka-lozinka-123").run(null);

        verify(korisnikRepository, never()).save(any());
    }

    @Test
    void testKratkaLozinkaZaustavljaPokretanje() {
        when(korisnikRepository.existsByUloga(Uloga.ADMIN)).thenReturn(false);

        assertThrows(IllegalStateException.class,
                () -> bootstrap("vlasnik@glumac.rs", "kratka").run(null));
        verify(korisnikRepository, never()).save(any());
    }

    @Test
    void testEmailVecZauzetZaustavljaPokretanje() {
        when(korisnikRepository.existsByUloga(Uloga.ADMIN)).thenReturn(false);
        when(korisnikRepository.existsByEmail("pera@gmail.com")).thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> bootstrap("pera@gmail.com", "dugacka-lozinka-123").run(null));
        verify(korisnikRepository, never()).save(any());
    }
}
