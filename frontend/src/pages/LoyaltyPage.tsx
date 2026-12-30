import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { motion } from 'motion/react';
import { useAuth } from '../context/AuthContext';
import { useKartica } from '../context/KarticaContext';
import { NalogPlus, Kesa } from '../components/Doodle';
import PecatKartica from '../components/PecatKartica';
import { brojPecata } from '../utils/kartica';
import Ucitavanje from '../components/Ucitavanje';
import type { Porudzbina } from '../types/porudzbina';
import * as porudzbineApi from '../api/porudzbine';
import styles from './LoyaltyPage.module.css';

// Datum aktivnosti — "danas", "juče" ili kratki datum
function formatirajDatum(iso: string): string {
    const d = new Date(iso);
    const danas = new Date();
    const juce = new Date();
    juce.setDate(danas.getDate() - 1);
    if (d.toDateString() === danas.toDateString()) return 'danas';
    if (d.toDateString() === juce.toDateString()) return 'juče';
    return d.toLocaleDateString('sr-RS', { day: 'numeric', month: 'long' });
}

// Ulazak sekcija pri skrolu
const ulazak = {
    initial: { opacity: 0, y: 28 },
    whileInView: { opacity: 1, y: 0 },
    viewport: { once: true, amount: 0.2 },
    transition: { duration: 0.55, ease: [0.22, 1, 0.36, 1] as const },
};

export default function LoyaltyPage() {
    const { korisnik, token } = useAuth();
    const { pravila, kartica } = useKartica();
    const navigate = useNavigate();

    const [porudzbine, setPorudzbine] = useState<Porudzbina[]>([]);
    const [loadingStats, setLoadingStats] = useState(true);

    // Statistika + aktivnosti iz istorije porudžbina
    useEffect(() => {
        if (!korisnik || !token) {
            setLoadingStats(false);
            return;
        }
        porudzbineApi.getMoje(0, 100)
            .then(data => {
                const lista = Array.isArray(data) ? data : (data.content ?? []);
                setPorudzbine(lista);
            })
            .catch(() => { })
            .finally(() => setLoadingStats(false));
    }, [korisnik, token]);

    const gratis = kartica?.gratisPalacinki ?? 0;
    const puna = pravila?.pecataZaGratis ?? 0;
    // Kad ima punu karticu, prikazuje se ona, a pečati za sledeću su ispod.
    const otisnuto = gratis > 0 ? puna : kartica?.pecata ?? 0;

    const sad = new Date();
    const ovajMesec = porudzbine.filter(p => {
        const d = new Date(p.datum);
        return d.getFullYear() === sad.getFullYear()
            && d.getMonth() === sad.getMonth()
            && p.status === 'REALIZOVANA';
    }).length;

    const realizovane = porudzbine.filter(p => p.status === 'REALIZOVANA');
    const gratisDoSada = realizovane.filter(p => p.stavke.some(st => st.gratis)).length;

    // Poslednje aktivnosti: porudžbine koje su donele pečat ili potrošile karticu
    const aktivnosti = realizovane
        .filter(p => p.pecat || p.stavke.some(st => st.gratis))
        .slice(0, 4);

    return (
        <div className={styles.stranica}>

            {/* ── Tamni filmski hero ── */}
            <section className={styles.hero}>
                <h1 className={styles.heroNaslov}>
                    {korisnik ? (
                        <>Tvoja <em className={styles.heroAkcenat}>kartica.</em></>
                    ) : (
                        <>Popuni karticu. <em className={styles.heroAkcenat}>Palačinka je gratis.</em></>
                    )}
                </h1>
                {pravila && (
                    <p className={styles.heroLede}>
                        {brojPecata(pravila.pecataZaGratis)}, pa jedna palačinka na naš račun
                    </p>
                )}
            </section>

            {/* ── Ulaznica ── */}
            <div className={styles.ulaznicaWrap}>
                <motion.div
                    className={styles.ulaznica}
                    initial={{ opacity: 0, y: 30 }}
                    animate={{ opacity: 1, y: 0 }}
                    transition={{ duration: 0.7, ease: [0.22, 1, 0.36, 1] }}
                >
                    {!korisnik && (
                        <span className={styles.ulaznicaStiker}>ovako izgleda tvoja kartica</span>
                    )}

                    <div className={styles.ulazLevo}>
                        <span className={styles.ulazLabela}>PEČAT-KARTICA</span>
                        <h2 className={korisnik ? styles.ulazIme : styles.ulazImeGost}>
                            {korisnik?.ime ?? 'TVOJE IME'}
                        </h2>

                        {puna > 0 && (
                            <div className={styles.polja}>
                                <PecatKartica pecata={otisnuto} ukupno={puna} />
                            </div>
                        )}

                        {korisnik && (
                            <div className={styles.ulazStats}>
                                <div className={styles.ulazStat}>
                                    <div className={styles.statB}>{loadingStats ? '—' : ovajMesec}</div>
                                    <div className={styles.statL}>porudžbina ovaj mesec</div>
                                </div>
                                <div className={styles.ulazStat}>
                                    <div className={styles.statB}>{loadingStats ? '—' : gratisDoSada}</div>
                                    <div className={styles.statL}>gratis do sada</div>
                                </div>
                            </div>
                        )}
                    </div>

                    {/* Perforirani kupon */}
                    <div className={styles.ulazKupon}>
                        {!korisnik ? (
                            <>
                                <button className={styles.naruci} onClick={() => navigate('/register')}>
                                    Napravi nalog <NalogPlus size={23} strokeWidth={2.4} />
                                </button>
                                <Link to="/login" className={styles.kuponLink}>već imam nalog</Link>
                            </>
                        ) : !kartica || !pravila ? (
                            <Ucitavanje tekst="učitavam" size={24} />
                        ) : gratis > 0 ? (
                            <>
                                <div className={styles.kuponGlava}>
                                    <span className={styles.kuponEyeb}>kartica je puna</span>
                                    <span className={styles.kuponNivo}>
                                        {gratis === 1 ? 'Palačinka je gratis' : `Gratis palačinke: ${gratis}`}
                                    </span>
                                    <span className={styles.kuponPopust}>do {pravila.najvisaCena} RSD</span>
                                </div>
                                <div>
                                    <Link to="/meni" className={styles.naruci}>Izaberi je</Link>
                                    {kartica.pecata > 0 && (
                                        <span className={styles.kuponJos}>
                                            na sledećoj kartici već {brojPecata(kartica.pecata)}
                                        </span>
                                    )}
                                </div>
                            </>
                        ) : (
                            <>
                                <div className={styles.kuponGlava}>
                                    <span className={styles.kuponEyeb}>do gratis palačinke</span>
                                    <span className={styles.kuponNivo}>još {brojPecata(puna - kartica.pecata)}</span>
                                </div>
                                <Link to="/meni" className={styles.naruci}>
                                    Poruči <Kesa size={23} strokeWidth={2} />
                                </Link>
                            </>
                        )}
                    </div>
                </motion.div>
            </div>

            {/* ── Sadržaj: pravila + aktivnosti ── */}
            <div className={korisnik ? styles.sadrzaj : styles.sadrzajGost}>
                <motion.div {...ulazak}>
                    <span className={styles.kSekc}>kako radi</span>
                    {pravila && (
                        <ul className={styles.kakoRadiLista}>
                            <li>pečat donosi svaka porudžbina preko sajta od bar <b>{pravila.minimalanIznos} RSD</b>, bez obzira na broj palačinki</li>
                            <li>upiše se sam kad <b>preuzmeš</b> porudžbinu</li>
                            <li>za <b>{brojPecata(pravila.pecataZaGratis)}</b> uzimaš palačinku do <b>{pravila.najvisaCena} RSD</b> gratis, jednu po porudžbini</li>
                            <li>gratis palačinku biraš u korpi, a dodaci na njoj se plaćaju</li>
                            <li>ako se porudžbina otkaže, pečati ti se vraćaju</li>
                            <li>Wolt i Glovo ne donose pečate</li>
                        </ul>
                    )}
                </motion.div>

                {/* Poslednje aktivnosti (samo ulogovan) */}
                {korisnik && (
                    <motion.div {...ulazak}>
                        <span className={styles.kSekc}>poslednje na kartici</span>
                        <div style={{ marginTop: 18 }}>
                            {loadingStats ? (
                                <Ucitavanje tekst="učitavam" size={24} />
                            ) : aktivnosti.length === 0 ? (
                                <p className={styles.aktPrazno}>
                                    još nema pečata, prvi stiže kad preuzmeš porudžbinu
                                </p>
                            ) : (
                                aktivnosti.map(p => (
                                    <div key={p.porudzbinaId} className={styles.aktRed}>
                                        <div style={{ minWidth: 0 }}>
                                            <span className={styles.aktNaziv}>
                                                Porudžbina #{p.porudzbinaId}
                                            </span>
                                            <span className={styles.aktDatum}>{formatirajDatum(p.datum)}</span>
                                        </div>
                                        <span className={styles.aktRazmak} />
                                        <span className={styles.aktBodovi}>
                                            {p.stavke.some(st => st.gratis) && <>gratis palačinka<br /></>}
                                            {p.pecat && '+1 pečat'}
                                        </span>
                                    </div>
                                ))
                            )}
                        </div>
                        <Link to="/istorija" className={styles.aktLink}>sve porudžbine</Link>
                    </motion.div>
                )}
            </div>
        </div>
    );
}
