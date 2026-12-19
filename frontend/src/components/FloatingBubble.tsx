import { useEffect, useState } from 'react';
import { motion } from 'motion/react';
import { useLocation } from 'react-router-dom';
import { useCart } from '../context/CartContext';
import { najvaznija, useAktivnaPorudzbina } from '../context/AktivnaPorudzbinaContext';
import { Korpa, Klose } from './Doodle';
import styles from './FloatingBubble.module.css';

function useIsDesktop() {
    const [isDesktop, setIsDesktop] = useState(() => window.innerWidth > 1000);
    useEffect(() => {
        const mq = window.matchMedia('(min-width: 1001px)');
        const handler = (e: MediaQueryListEvent) => setIsDesktop(e.matches);
        mq.addEventListener('change', handler);
        return () => mq.removeEventListener('change', handler);
    }, []);
    return isDesktop;
}

function formatirajCenu(cena: number): string {
    return `${cena.toLocaleString('sr-RS')} RSD`;
}

/**
 * Floating dugme, dole desno na svakoj strani: prazna korpa (utišano), stavke
 * u korpi (pilula sa cenom) i porudžbina u toku (zeleno, pulsira). Dok traje
 * porudžbina, prazna korpa se krije, a puna stoji pored: kupac sme da naruči još.
 */
export default function FloatingBubble() {
    const { ukupnoStavki, ukupnaCena, otvoriDrawer } = useCart();
    const { pracene, otvoriPracenje } = useAktivnaPorudzbina();
    const { pathname } = useLocation();
    const isDesktop = useIsDesktop();

    const glavna = najvaznija(pracene);
    const imaStavki = ukupnoStavki > 0;
    // Na Meniju (desktop) korpa već stoji desno, pa dugme za nju tu ne treba.
    const prikaziKorpu = !(isDesktop && pathname === '/meni') && (imaStavki || !glavna);

    if (!glavna && !prikaziKorpu) return null;
    // Na panelu zaposlenih i u admin panelu dugme nema smisla — to su radni
    // ekrani, ne kupovina.
    if (pathname.startsWith('/panel') || pathname.startsWith('/admin')) return null;

    const stanje = !glavna ? null
        : glavna.status === 'OTKAZANA' ? 'otkazana'
            : glavna.status === 'SPREMNA' || glavna.status === 'REALIZOVANA' ? 'spremna!'
                : glavna.preostaloMin !== null
                    ? (glavna.preostaloMin > 0 ? `~${glavna.preostaloMin} min` : 'još malo…')
                    : null;
    // Stanje najvažnije, pa koliko ih još ima: „spremna! +1".
    const badge = [stanje, pracene.length > 1 ? `+${pracene.length - 1}` : null].filter(Boolean).join(' ');

    return (
        <div className={styles.wrap}>
            {prikaziKorpu && <motion.button
                className={`${styles.bub} ${imaStavki ? styles.pilula : styles.prazna}`}
                onClick={otvoriDrawer}
                // "Poskok" na svaku dodatu stavku
                key={ukupnoStavki}
                initial={false}
                animate={{ scale: [1, 1.12, 1] }}
                transition={{ duration: 0.35 }}
                whileTap={{ scale: 0.92 }}
                aria-label="Korpa"
            >
                <Korpa size={imaStavki ? 20 : 24} />
                {imaStavki && (
                    <>
                        <motion.span
                            className={styles.cena}
                            key={ukupnaCena}
                            initial={{ scale: 1.15 }}
                            animate={{ scale: 1 }}
                        >
                            {formatirajCenu(ukupnaCena)}
                        </motion.span>
                        <span className={styles.badge}>{ukupnoStavki}</span>
                    </>
                )}
            </motion.button>}

            {glavna && (
                <motion.button
                    className={`${styles.bub} ${styles.ziv}`}
                    onClick={() => otvoriPracenje()}
                    initial={{ scale: 0, opacity: 0 }}
                    animate={{ scale: 1, opacity: 1 }}
                    whileTap={{ scale: 0.92 }}
                    aria-label={pracene.length > 1 ? `Praćenje porudžbina (${pracene.length})` : 'Praćenje porudžbine'}
                >
                    <Klose size={24} />
                    {badge && <span className={styles.minBadge}>{badge}</span>}
                </motion.button>
            )}
        </div>
    );
}
