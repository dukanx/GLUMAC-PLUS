import { createContext, useContext, useState, useEffect, useMemo } from 'react';
import type { Korisnik, LoyaltyProgram } from '../types/korisnik';
import * as authApi from '../api/auth';
import { DOGADJAJ_SESIJA_ISTEKLA } from '../api/client';

// ── Tipovi ──
interface AuthContextTip {
    korisnik: Korisnik | null;
    token: string | null;
    popust: number;
    loyaltyProgrami: LoyaltyProgram[];
    login: (korisnik: Korisnik, token: string) => void;
    logout: () => void;
    osvezi: () => Promise<void>;
}

// ── Kreiranje konteksta ──
const AuthContext = createContext<AuthContextTip | null>(null);

// ── Provider — obmotava celu aplikaciju ──
export function AuthProvider({ children }: { children: React.ReactNode }) {
    const [korisnik, setKorisnik] = useState<Korisnik | null>(() => {
        const json = localStorage.getItem('korisnik');
        return json ? JSON.parse(json) : null;
    });

    const [token, setToken] = useState<string | null>(() => {
        return localStorage.getItem('token');
    });

    const [loyaltyProgrami, setLoyaltyProgrami] = useState<LoyaltyProgram[]>([]);

    useEffect(() => {
        authApi.getLoyaltyProgrami()
            .then(setLoyaltyProgrami)
            .catch(() => setLoyaltyProgrami([]));
    }, []);

    const popust = useMemo(() => {
        if (!korisnik?.loyaltyNivo) return 0;
        return loyaltyProgrami.find(p => p.nivo === korisnik.loyaltyNivo)?.popust ?? 0;
    }, [korisnik?.loyaltyNivo, loyaltyProgrami]);

    const login = (noviKorisnik: Korisnik, noviToken: string) => {
        localStorage.setItem('korisnik', JSON.stringify(noviKorisnik));
        localStorage.setItem('token', noviToken);
        setKorisnik(noviKorisnik);
        setToken(noviToken);
    };

    const logout = () => {
        localStorage.removeItem('korisnik');
        localStorage.removeItem('token');
        sessionStorage.removeItem('mojaKorpa');
        // Očisti i trag porudžbina u toku (uklj. stare ključeve iz ranijih verzija)
        localStorage.removeItem('aktivne_porudzbine_start');
        localStorage.removeItem('aktivna_porudzbina_id');
        localStorage.removeItem('aktivna_porudzbina_start');
        setKorisnik(null);
        setToken(null);
    };

    // Istekao token: `apiFetch` javi 401 kroz događaj, ovde se odjavljuje.
    // Zastavica u sessionStorage preživi redirect na /login, gde se pročita
    // i obriše, pa korisnik vidi zašto je izbačen.
    useEffect(() => {
        const naIstek = () => {
            if (!localStorage.getItem('token')) return;   // već odjavljen
            sessionStorage.setItem('sesijaIstekla', '1');
            logout();
        };
        window.addEventListener(DOGADJAJ_SESIJA_ISTEKLA, naIstek);
        return () => window.removeEventListener(DOGADJAJ_SESIJA_ISTEKLA, naIstek);
    }, []);

    // Osvežavanje podatke o korisniku sa servera
    const osvezi = async () => {
        if (!token) return;
        try {
            const data = await authApi.getMe();
            setKorisnik(data);
            localStorage.setItem('korisnik', JSON.stringify(data));
        } catch {
            // tihi fail
        }
    };

    return (
        <AuthContext.Provider value={{ korisnik, token, popust, loyaltyProgrami, login, logout, osvezi }}>
            {children}
        </AuthContext.Provider>
    );
}

// ── Custom hook — koristiš ovo u komponentama ──
export function useAuth() {
    const context = useContext(AuthContext);
    if (!context) {
        throw new Error('useAuth mora biti unutar AuthProvider-a');
    }
    return context;
}