import type { StavkaKorpe } from '../types/proizvod';
import { useCart } from '../context/CartContext';
import { useKartica } from '../context/KarticaContext';
import styles from './GratisIzbor.module.css';

/** Red ispod stavke korpe: ponuda da jedan komad bude gratis, ili potvrda da jeste. */
export function GratisUzStavku({ stavka }: { stavka: StavkaKorpe }) {
    const { gratisStavka, mozeBitiGratis, izaberiGratis } = useKartica();
    if (!mozeBitiGratis(stavka)) return null;

    if (gratisStavka?.id === stavka.id) {
        return (
            <p className={styles.izabrano}>
                {stavka.kolicina > 1 ? 'jedna je gratis' : 'ova je gratis'}
                {stavka.dodaci.length > 0 && ', dodaci se plaćaju'}
                <button className={styles.dugme} onClick={() => izaberiGratis(null)}>poništi</button>
            </p>
        );
    }
    return (
        <button className={styles.dugme} onClick={() => izaberiGratis(stavka.id)}>uzmi ovu gratis</button>
    );
}

/** Iznad ukupnog iznosa: koliko je oduzeto, ili podsetnik da puna kartica čeka. */
export function GratisRacun({ klasaReda }: { klasaReda: string }) {
    const { korpa } = useCart();
    const { pravila, kartica, gratisStavka, gratisIznos, mozeBitiGratis } = useKartica();

    if (gratisStavka) {
        return (
            <div className={klasaReda}>
                <span>gratis palačinka</span>
                <span>−{gratisIznos} RSD</span>
            </div>
        );
    }
    if (!pravila || !kartica || kartica.gratisPalacinki === 0) return null;
    return (
        <p className={styles.podsetnik}>
            {korpa.some(mozeBitiGratis)
                ? 'Kartica ti je puna. Izaberi koju palačinku iz korpe uzimaš gratis.'
                : `Kartica ti je puna. Dodaj palačinku do ${pravila.najvisaCena} RSD i uzmi je gratis.`}
        </p>
    );
}
