// Pečat-kartica servis: javna pravila i kartica prijavljenog gosta.
import { apiFetch } from './client';
import type { Kartica, KarticaPravila, KarticaPregled, PecatiGosta } from '../types/kartica';

export function getPravila() {
    return apiFetch<KarticaPravila>('/api/kartica/pravila');
}

export function getMoja() {
    return apiFetch<Kartica>('/api/kartica', { auth: true });
}

/* ── Admin panel ── */

export function getPregled(od: string, doDatuma: string) {
    return apiFetch<KarticaPregled>('/api/kartica/pregled', { auth: true, query: { od, do: doDatuma } });
}

/** Gosti bez ijednog slobodnog pečata nisu u spisku. */
export function getPecatiGostiju() {
    return apiFetch<PecatiGosta[]>('/api/kartica/gosti', { auth: true });
}

/** Šalje se promena, ne novo stanje, da se dva istovremena dodavanja saberu. */
export function ispraviPecate(korisnikId: number, promena: number) {
    return apiFetch<PecatiGosta>(`/api/kartica/gosti/${korisnikId}`, {
        method: 'PATCH',
        body: { promena },
        auth: true,
    });
}
