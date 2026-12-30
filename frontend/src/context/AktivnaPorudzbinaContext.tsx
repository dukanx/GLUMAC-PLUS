import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react';
import type { ReactNode } from 'react';
import type { Porudzbina } from '../types/porudzbina';
import { useAuth } from './AuthContext';
import { useKartica } from './KarticaContext';
import * as porudzbineApi from '../api/porudzbine';
import { ApiError } from '../api/client';

// Porudžbine u toku dele floating dugme, popover praćenja i strana Porudžbine.
// Kupac ih može imati više (backend dozvoljava do 3), pa se prate sve.
// Autoritativan izvor je backend (/api/porudzbine/aktivne) — vezan za ULOGOVANOG KUPCA.
// Gost i zaposleni/admin NEMAJU aktivne porudžbine (bugfix: ranije je localStorage
// prikazivao tuđu/staru porudžbinu svima na istom browseru).

/** Porudžbina koja se prati, sa izračunatim preostalim vremenom. */
export interface PracenaPorudzbina extends Porudzbina {
    /** Preostali minuti do procene (null dok kuhinja ne prihvati i kad je gotova). */
    preostaloMin: number | null;
}

interface AktivnaPorudzbinaCtx {
    /** U toku, plus tek završene dok kupac ne vidi i ne zatvori ishod. */
    pracene: PracenaPorudzbina[];
    /** Porudžbina prikazana u praćenju; može biti poznat samo id dok se učitava. */
    izabranaId: number | null;
    pracenjeOtvoreno: boolean;
    /** Bez id-ja otvara onu koja je kupcu najvažnija. */
    otvoriPracenje: (id?: number) => void;
    zatvoriPracenje: () => void;
    /** Poziva se posle kreiranja porudžbine — odmah otvara njeno praćenje. */
    postaviAktivnu: (id: number) => void;
}

const AktivnaPorudzbinaContext = createContext<AktivnaPorudzbinaCtx>(null!);

const LS_POCECI = 'aktivne_porudzbine_start';
const INTERVAL_MS = 8000;
const PREUZETA_PRIKAZ_MS = 5000;

const jeZavrsena = (p: Porudzbina) => p.status === 'REALIZOVANA' || p.status === 'OTKAZANA';

// Trenutak od kog se odbrojava procena, za svaku porudžbinu posebno.
function procitajPocetke(): Record<string, number> {
    try {
        const v = JSON.parse(localStorage.getItem(LS_POCECI) ?? '{}');
        return v && typeof v === 'object' ? v : {};
    } catch {
        return {};
    }
}

/** Upisuje početak za novoprihvaćene i briše one koje se više ne prate. */
function uskladiPocetke(porudzbine: Porudzbina[]) {
    const stari = procitajPocetke();
    const novi: Record<string, number> = {};
    for (const p of porudzbine) {
        if (p.procenjenoVreme != null && !jeZavrsena(p)) {
            novi[p.porudzbinaId] = stari[p.porudzbinaId] ?? Date.now();
        }
    }
    localStorage.setItem(LS_POCECI, JSON.stringify(novi));
}

function preostalo(p: Porudzbina, sada: number): number | null {
    if (p.procenjenoVreme == null || jeZavrsena(p)) return null;
    const start = procitajPocetke()[p.porudzbinaId] ?? sada;
    return Math.ceil(p.procenjenoVreme - (sada - start) / 60000);
}

/** Spremna za preuzimanje je najvažnija, pa ona kojoj je ostalo najmanje. */
export function najvaznija(pracene: PracenaPorudzbina[]): PracenaPorudzbina | null {
    const spremna = pracene.find(p => p.status === 'SPREMNA');
    if (spremna) return spremna;
    return [...pracene].sort((a, b) => (a.preostaloMin ?? Infinity) - (b.preostaloMin ?? Infinity))[0] ?? null;
}

/** 404 znači da porudžbine nema; ostale greške idu dalje, pa se proba u sledećem krugu. */
async function dohvatiAkoPostoji(id: number): Promise<Porudzbina | null> {
    try {
        return await porudzbineApi.getJedan(id);
    } catch (e) {
        if (e instanceof ApiError && e.status === 404) return null;
        throw e;
    }
}

export function AktivnaPorudzbinaProvider({ children }: { children: ReactNode }) {
    const { korisnik, token } = useAuth();
    const { osvezi: osveziKarticu } = useKartica();
    // Samo običan kupac prati porudžbine.
    const jeKupac = !!korisnik && korisnik.uloga !== 'ADMIN' && korisnik.uloga !== 'ZAPOSLENI';

    const [porudzbine, setPorudzbine] = useState<Porudzbina[]>([]);
    const [izabranaId, setIzabranaId] = useState<number | null>(null);
    const [pracenjeOtvoreno, setPracenjeOtvoreno] = useState(false);
    const [sada, setSada] = useState(() => Date.now());

    // Iste vrednosti za kod posle `await`, gde bi state iz zatvorenja bio zastareo.
    const porudzbineRef = useRef<Porudzbina[]>([]);
    const izabranaRef = useRef<number | null>(null);
    // Odgovor koji nije na poslednji poslat zahtev se odbacuje.
    const redniBroj = useRef(0);
    const tajmeri = useRef<number[]>([]);

    const upisi = useCallback((nove: Porudzbina[]) => {
        porudzbineRef.current = nove;
        uskladiPocetke(nove);
        setPorudzbine(nove);
        setSada(Date.now());
    }, []);

    const izaberi = useCallback((id: number | null) => {
        izabranaRef.current = id;
        setIzabranaId(id);
    }, []);

    /** Sklanja završenu porudžbinu; ako je baš ona prikazana, zatvara praćenje. */
    const skloni = useCallback((id: number) => {
        upisi(porudzbineRef.current.filter(p => p.porudzbinaId !== id));
        if (izabranaRef.current === id) {
            izaberi(null);
            setPracenjeOtvoreno(false);
        }
    }, [upisi, izaberi]);

    const osvezi = useCallback(async () => {
        const broj = ++redniBroj.current;
        try {
            const aktivne = await porudzbineApi.getAktivne();

            // Porudžbina koje više nema među aktivnima je završena. Pitamo kako,
            // da kupac vidi „preuzeta" ili „otkazana", a ne da samo nestane.
            const poznate = porudzbineRef.current;
            const traziSe = new Set(poznate.filter(p => !jeZavrsena(p)).map(p => p.porudzbinaId));
            if (izabranaRef.current !== null) traziSe.add(izabranaRef.current);
            for (const p of [...aktivne, ...poznate.filter(jeZavrsena)]) traziSe.delete(p.porudzbinaId);
            const ishodi = await Promise.all([...traziSe].map(dohvatiAkoPostoji));

            // Preuzeta donosi pečat, a otkazana vraća potrošene. Pre prikaza ishoda,
            // da poruka „još 2 pečata" ne pokaže staro stanje.
            if (ishodi.some(p => p !== null && jeZavrsena(p))) await osveziKarticu();

            if (broj !== redniBroj.current) return;

            const prethodne = porudzbineRef.current;
            const nove = [
                ...prethodne.filter(jeZavrsena),
                ...ishodi.filter((p): p is Porudzbina => p !== null),
                ...aktivne,
            ].sort((a, b) => a.porudzbinaId - b.porudzbinaId);
            upisi(nove);

            if (izabranaRef.current !== null && !nove.some(p => p.porudzbinaId === izabranaRef.current)) {
                izaberi(null);
                setPracenjeOtvoreno(false);
            }

            // Promena koju kupac treba odmah da vidi: spremna, preuzeta ili otkazana.
            for (const p of nove) {
                const pre = prethodne.find(x => x.porudzbinaId === p.porudzbinaId);
                if (!pre || pre.status === p.status) continue;
                if (p.status !== 'SPREMNA' && !jeZavrsena(p)) continue;
                izaberi(p.porudzbinaId);
                setPracenjeOtvoreno(true);
                // Preuzeta — kratko prikaži potvrdu pa skloni.
                if (p.status === 'REALIZOVANA') {
                    tajmeri.current.push(window.setTimeout(() => skloni(p.porudzbinaId), PREUZETA_PRIKAZ_MS));
                }
            }
        } catch {
            // Mreža ili server: zadrži poslednje poznato, sledeći krug proba opet.
        }
    }, [upisi, izaberi, skloni, osveziKarticu]);

    // Na promenu korisnika kreni od nule; kupac pita server, ostali nemaju šta da prate.
    useEffect(() => {
        redniBroj.current++;   // odgovor za prethodnog korisnika više ne važi
        porudzbineRef.current = [];
        izabranaRef.current = null;
        setPorudzbine([]);
        setIzabranaId(null);
        setPracenjeOtvoreno(false);
        if (jeKupac) osvezi();
        else localStorage.removeItem(LS_POCECI);
    }, [jeKupac, korisnik?.id, token, osvezi]);

    // Periodično osvežavanje samo dok ima šta da se prati.
    const imaStaDaSePrati = jeKupac && (porudzbine.length > 0 || izabranaId !== null);
    useEffect(() => {
        if (!imaStaDaSePrati) return;
        const interval = setInterval(osvezi, INTERVAL_MS);
        return () => clearInterval(interval);
    }, [imaStaDaSePrati, osvezi]);

    useEffect(() => {
        const t = tajmeri.current;
        return () => t.forEach(clearTimeout);
    }, []);

    // `sada` se pomera na svako osvežavanje, pa minuti teku i bez posebnog tajmera.
    const pracene = porudzbine.map(p => ({ ...p, preostaloMin: preostalo(p, sada) }));

    return (
        <AktivnaPorudzbinaContext.Provider value={{
            pracene,
            izabranaId,
            pracenjeOtvoreno,
            otvoriPracenje: (id) => {
                const cilj = id ?? najvaznija(pracene)?.porudzbinaId ?? null;
                if (cilj === null) return;
                izaberi(cilj);
                setPracenjeOtvoreno(true);
            },
            zatvoriPracenje: () => {
                setPracenjeOtvoreno(false);
                const prikazana = porudzbineRef.current.find(p => p.porudzbinaId === izabranaRef.current);
                if (prikazana && jeZavrsena(prikazana)) skloni(prikazana.porudzbinaId);
            },
            postaviAktivnu: (id) => {
                izaberi(id);
                setPracenjeOtvoreno(true);
                osvezi();
            },
        }}>
            {children}
        </AktivnaPorudzbinaContext.Provider>
    );
}

export const useAktivnaPorudzbina = () => useContext(AktivnaPorudzbinaContext);
