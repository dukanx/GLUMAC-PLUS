// Ključ jednog pokušaja naručivanja (zaglavlje Idempotency-Key).
//
// Ako isti zahtev ode dvaput (dupli klik, ili mreža pukne pa kupac klikne opet),
// oba nose isti ključ i server drugi put vrati istu porudžbinu umesto nove.
// Zato ključ ostaje isti dok se sadržaj ne promeni i dok naručivanje ne uspe.

let poslednji: { sadrzaj: string; kljuc: string } | null = null;

/** Vraća ključ za dati sadržaj porudžbine; isti sadržaj dobija isti ključ. */
export function kljucZa(sadrzaj: unknown): string {
    const potpis = JSON.stringify(sadrzaj);
    if (poslednji?.sadrzaj !== potpis) {
        poslednji = { sadrzaj: potpis, kljuc: noviUuid() };
    }
    return poslednji.kljuc;
}

/** Zove se kad naručivanje uspe, da sledeća ista porudžbina bude nova. */
export function potrosiKljuc() {
    poslednji = null;
}

// crypto.randomUUID postoji samo na https i localhost. Kad se sajt u razvoju
// otvori sa telefona preko http://192.168..., mora ručno.
function noviUuid(): string {
    if (typeof crypto.randomUUID === 'function') return crypto.randomUUID();
    const b = crypto.getRandomValues(new Uint8Array(16));
    b[6] = (b[6] & 0x0f) | 0x40;
    b[8] = (b[8] & 0x3f) | 0x80;
    const h = Array.from(b, x => x.toString(16).padStart(2, '0')).join('');
    return `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20)}`;
}
