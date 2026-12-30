import { brojPecata } from '../utils/kartica';
import styles from './PecatKartica.module.css';

interface Props {
    /** Koliko je polja otisnuto. */
    pecata: number;
    /** Koliko polja kartica ima. */
    ukupno: number;
}

/**
 * Polja pečat-kartice. Otisnuto polje je presavijena palačinka u rukom crtanom
 * krugu, svaka malo drugačije nagnuta, kao pravi pečat; prazno je samo obris.
 */
export default function PecatKartica({ pecata, ukupno }: Props) {
    return (
        <div className={styles.polja} role="img" aria-label={`${brojPecata(pecata)} od ${ukupno}`}>
            {Array.from({ length: ukupno }, (_, i) => (
                <svg
                    key={i}
                    className={i < pecata ? styles.otisnuto : styles.prazno}
                    style={i < pecata ? { transform: `rotate(${[-9, 6, -3, 11, -6][i % 5]}deg)` } : undefined}
                    viewBox="0 0 80 80" fill="none" stroke="currentColor"
                    strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"
                >
                    <path className={styles.krug} strokeWidth="3" d="M40 6 C 62 4, 76 18, 74 40 C 72 62, 58 75, 38 74 C 16 73, 5 58, 6 38 C 7 18, 22 8, 44 7" />
                    {i < pecata && (
                        <>
                            <path strokeWidth="3.4" d="M20 31 C 32 21, 49 21, 61 30 L 42 61 C 41 63, 39 63, 38 61 Z" />
                            <path strokeWidth="2.6" d="M41 25 C 42 37, 41 49, 40 61 M29 34 C 32 36, 34 40, 35 44" />
                        </>
                    )}
                </svg>
            ))}
        </div>
    );
}
