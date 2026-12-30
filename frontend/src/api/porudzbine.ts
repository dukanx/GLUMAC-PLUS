// Porudžbine servis — kreiranje, moje porudžbine, jedna porudžbina, otkazivanje.
// Ekvivalent Angular PorudzbinaService / Android ApiService porudžbina endpointa.
import { apiFetch } from './client';
import type { Porudzbina } from '../types/porudzbina';

export interface DodatakZahtev {
    proizvodId: number;
    kolicina: number;
}

export interface StavkaZahtev {
    proizvodId: number;
    kolicina: number;
    /** Gratis palačinka sa pečat-kartice; količina je tada 1. */
    gratis?: boolean;
    dodaci?: DodatakZahtev[];
}

export interface KreirajZahtev {
    tipPorudzbine: string;
    napomena: string | null;
    stavke: StavkaZahtev[];
}

// Backend za /moje može vratiti golu listu ili paginiran odgovor — pozivalac grana.
export interface StranicaOdgovor<T> {
    content: T[];
    totalPages: number;
    totalElements: number;
}

/** @param kljuc ključ pokušaja iz `utils/kljucZahteva`; isti ključ = ista porudžbina */
export function kreiraj(zahtev: KreirajZahtev, kljuc: string) {
    return apiFetch<Porudzbina>('/api/porudzbine', {
        method: 'POST',
        body: zahtev,
        zaglavlja: { 'Idempotency-Key': kljuc },
        auth: true,
    });
}

export function getMoje(page: number, size: number) {
    return apiFetch<Porudzbina[] | StranicaOdgovor<Porudzbina>>('/api/porudzbine/moje', {
        auth: true,
        query: { page, size },
    });
}

export function getJedan(id: number) {
    return apiFetch<Porudzbina>(`/api/porudzbine/${id}`, { auth: true });
}

// Porudžbine u toku ulogovanog kupca (prazna lista ako ih nema).
// Samo za ulogu KORISNIK — autoritativan izvor za floating dugme i praćenje.
export function getAktivne() {
    return apiFetch<Porudzbina[]>('/api/porudzbine/aktivne', { auth: true });
}

export function otkazi(id: number) {
    return apiFetch<void>(`/api/porudzbine/${id}/otkazi`, {
        method: 'POST',
        auth: true,
    });
}

/* ── Panel zaposlenog ── */

/** Sve porudžbine za panel (jedna velika strana; panel sam grupiše po statusu). */
export function getStranica(page = 0, size = 100) {
    return apiFetch<StranicaOdgovor<Porudzbina>>('/api/porudzbine/page', {
        auth: true,
        query: { page, size },
    });
}

/* ── Admin panel ── */

export interface PretragaFilter {
    /** Deo imena ili e-maila kupca, ili broj porudžbine. */
    q?: string;
    /** `yyyy-MM-dd`, uključivo. */
    od?: string;
    /** `yyyy-MM-dd`, takođe uključivo — backend sam pomera na kraj dana. */
    doDatuma?: string;
    status?: string;
}

/**
 * Istorija porudžbina. Filtriranje ide na bazi, ne u pregledaču — rezultat se
 * stranicira, pa bi sečenje posle dohvata dalo pogrešan broj strana.
 */
export function pretrazi(filter: PretragaFilter, page = 0, size = 20) {
    return apiFetch<StranicaOdgovor<Porudzbina>>('/api/porudzbine/pretraga', {
        auth: true,
        query: {
            page,
            size,
            q: filter.q || undefined,
            od: filter.od || undefined,
            doDatuma: filter.doDatuma || undefined,
            status: filter.status || undefined,
        },
    });
}

export function promeniStatus(id: number, status: string) {
    return apiFetch<void>(`/api/porudzbine/${id}/status`, {
        method: 'PATCH',
        auth: true,
        query: { status },
    });
}

export function postaviProcenjenoVreme(id: number, procenjenoVreme: number) {
    return apiFetch<void>(`/api/porudzbine/${id}/procenjeno-vreme`, {
        method: 'PATCH',
        auth: true,
        query: { procenjenoVreme },
    });
}
