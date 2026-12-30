import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import type { ReactNode } from 'react';
import type { Kartica, KarticaPravila } from '../types/kartica';
import type { StavkaKorpe } from '../types/proizvod';
import * as karticaApi from '../api/kartica';
import { mozeGratis } from '../utils/kartica';
import { useAuth } from './AuthContext';
import { useCart } from './CartContext';

interface KarticaContextTip {
    /** `null` dok se ne učitaju ili ako server ne odgovori; tada se kartica ne prikazuje. */
    pravila: KarticaPravila | null;
    /** Kartica prijavljenog gosta; `null` za neprijavljene. */
    kartica: Kartica | null;
    osvezi: () => Promise<void>;
    /** Stavka korpe od koje je jedan komad gratis, ili `null`. */
    gratisStavka: StavkaKorpe | null;
    /** Koliko se oduzima od korpe. */
    gratisIznos: number;
    /** Da li uz ovu stavku treba ponuditi „uzmi gratis". */
    mozeBitiGratis: (stavka: StavkaKorpe) => boolean;
    izaberiGratis: (stavkaId: string | null) => void;
}

const KarticaContext = createContext<KarticaContextTip | null>(null);

/**
 * Pečat-kartica i izbor gratis palačinke. Izbor stoji ovde, a ne u korpi, jer
 * ga dele bočna korpa i MiniKorpa, a zavisi i od kartice i od korpe.
 */
export function KarticaProvider({ children }: { children: ReactNode }) {
    const { korisnik, token } = useAuth();
    const { korpa } = useCart();
    const korisnikId = korisnik?.id ?? null;

    const [pravila, setPravila] = useState<KarticaPravila | null>(null);
    // Uz karticu se pamti čija je. Posle odjave ili promene naloga stara se tako
    // ne prikaže ni na trenutak, a zakasneo odgovor za prethodnog gosta ne smeta.
    const [ucitana, setUcitana] = useState<{ korisnikId: number; kartica: Kartica } | null>(null);
    const [izabranaId, setIzabranaId] = useState<string | null>(null);

    useEffect(() => {
        karticaApi.getPravila().then(setPravila).catch(() => setPravila(null));
    }, []);

    const osvezi = useCallback(async () => {
        if (korisnikId === null || !token) return;
        try {
            const kartica = await karticaApi.getMoja();
            setUcitana({ korisnikId, kartica });
        } catch {
            // Mreža ili server: ostaje poslednje poznato stanje.
        }
    }, [korisnikId, token]);

    useEffect(() => { osvezi(); }, [osvezi]);

    const kartica = ucitana && ucitana.korisnikId === korisnikId ? ucitana.kartica : null;

    const mozeBitiGratis = (stavka: StavkaKorpe) =>
        !!pravila && !!kartica && kartica.gratisPalacinki > 0 && mozeGratis(stavka, pravila);

    // Izvedeno iz korpe, pa izbor sam nestane kad se stavka ukloni ili kartica potroši.
    const gratisStavka = korpa.find(s => s.id === izabranaId && mozeBitiGratis(s)) ?? null;

    return (
        <KarticaContext.Provider value={{
            pravila, kartica, osvezi,
            gratisStavka,
            gratisIznos: gratisStavka ? Math.round(gratisStavka.proizvod.cena) : 0,
            mozeBitiGratis,
            izaberiGratis: setIzabranaId,
        }}>
            {children}
        </KarticaContext.Provider>
    );
}

export function useKartica() {
    const context = useContext(KarticaContext);
    if (!context) throw new Error('useKartica mora biti unutar KarticaProvider-a');
    return context;
}
