// Pečat-kartica servis: javna pravila i kartica prijavljenog gosta.
import { apiFetch } from './client';
import type { Kartica, KarticaPravila } from '../types/kartica';

export function getPravila() {
    return apiFetch<KarticaPravila>('/api/kartica/pravila');
}

export function getMoja() {
    return apiFetch<Kartica>('/api/kartica', { auth: true });
}
