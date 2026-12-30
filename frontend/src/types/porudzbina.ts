// Zajednički tipovi i labele za porudžbine — koristi se u korpi, istoriji, statusu, panelu i omiljenima.

export type TipPorudzbine = 'ZA_PONETI' | 'USPUT' | 'U_LOKALU';

// Status porudžbine — životni ciklus (isti kod u istoriji, statusu i panelu).
// NOVA → U_PRIPREMI (prihvaćena) → SPREMNA (čeka preuzimanje) → REALIZOVANA (preuzeta).
export type StatusPorudzbine = 'NOVA' | 'U_PRIPREMI' | 'SPREMNA' | 'REALIZOVANA' | 'OTKAZANA';

export const TIP_LABELE: Record<TipPorudzbine, string> = {
    ZA_PONETI: 'Za poneti',
    USPUT:     'Usput',
    U_LOKALU:  'U lokalu',
};

// Mapiranje naziva labele tipova
export function tipLabela(tip?: string): string {
    if (!tip) return '';
    return TIP_LABELE[tip as TipPorudzbine] ?? tip;
}

// Dodatak na stavci porudžbine (naziv i cena zapamćeni u trenutku porudžbine).
export interface StavkaDodatak {
    nazivProizvoda: string;
    kolicina: number;
    cena: number;
}

// Stavka porudžbine (superset — `iznosStavke` koristi istorija; panel ga ne prikazuje).
export interface StavkaPorudzbine {
    nazivProizvoda: string;
    kolicina: number;
    cena: number;
    iznosStavke: number;
    gratis?: boolean;                 // gratis palačinka sa pečat-kartice
    dodaci?: StavkaDodatak[];
}

// Porudžbina (superset polja iz istorije i panela; opciona polja su view-specifična).
export interface Porudzbina {
    porudzbinaId: number;
    datum: string;
    status: StatusPorudzbine;
    ukupanIznos: number;
    originalnaCena?: number;          // puna cena, pre gratis palačinke
    pecat?: boolean;                  // da li je donela pečat (istorija i praćenje)
    procenjenoVreme?: number | null;  // panel
    korisnikIme?: string;             // panel
    napomena?: string;
    tipPorudzbine?: string;
    stavke: StavkaPorudzbine[];
}