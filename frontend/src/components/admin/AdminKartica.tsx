import { useCallback, useMemo, useState } from 'react';
import Ucitavanje from '../Ucitavanje';
import * as api from '../../api/kartica';
import type { KarticaPregled } from '../../types/kartica';
import { useKartica } from '../../context/KarticaContext';
import { useSekcija } from './kes';
import { Kpi } from './AdminPregled';
import { dinara, uPolje } from './format';
import styles from './Admin.module.css';

const PRAZNO: KarticaPregled = {
    prviPut: 0, vratiliSe: 0, prerano: 0, rokDana: 30,
    pecata: 0, gratisPalacinki: 0, poklonjeno: 0, punihKartica: 0,
};

/**
 * Admin → Pečat-kartica: da li se gosti vraćaju i koliko je poklonjeno.
 *
 * Pravila se ovde samo prikazuju. Menjaju se u `application.properties`, jer
 * promena usred rada menja i kartice koje su gosti već počeli da pune.
 */
export default function AdminKartica() {
    const { pravila } = useKartica();
    const danas = useMemo(() => new Date(), []);
    const preN = useCallback((dana: number) => {
        const d = new Date(danas);
        d.setDate(danas.getDate() - dana);
        return uPolje(d);
    }, [danas]);

    // Tri meseca: kraći period skoro da nema goste kojima je rok za povratak prošao.
    const [od, setOd] = useState(() => preN(89));
    const [doDatuma, setDoDatuma] = useState(() => uPolje(danas));

    const dohvati = useCallback(() => api.getPregled(od, doDatuma), [od, doDatuma]);
    const { podaci: p, ucitava, greska } = useSekcija(`kartica:${od}:${doDatuma}`, dohvati, PRAZNO);

    return (
        <div>
            <header className={styles.glava}>
                <div>
                    <span className={styles.eyeb}>da li se vraćaju</span>
                    <h1 className={styles.naslov}>Pečat-kartica</h1>
                </div>
            </header>

            <div className={styles.filteri}>
                <label className={styles.filterPolje}>
                    <span className={styles.lab}>od</span>
                    <input type="date" className={styles.unosVreme} value={od} required
                           onChange={e => e.target.value && setOd(e.target.value)} max={doDatuma} />
                </label>
                <label className={styles.filterPolje}>
                    <span className={styles.lab}>do</span>
                    <input type="date" className={styles.unosVreme} value={doDatuma} required
                           onChange={e => e.target.value && setDoDatuma(e.target.value)} min={od} />
                </label>
            </div>

            {greska ? (
                <p className={styles.greska}>{greska}</p>
            ) : ucitava ? (
                <Ucitavanje tekst="računam" />
            ) : (
                <>
                    <div className={styles.kpiRed}>
                        <Kpi istaknuto
                             oznaka={`vratilo se za ${p.rokDana} dana`}
                             vrednost={p.prviPut === 0 ? '—' : `${Math.round((p.vratiliSe / p.prviPut) * 100)}%`}
                             jedinica={p.prviPut === 0 ? 'još nema podataka' : `${p.vratiliSe} od ${p.prviPut} novih gostiju`} />
                        <Kpi oznaka="upisano pečata" vrednost={String(p.pecata)} jedinica="u periodu" />
                        <Kpi oznaka="gratis palačinki" vrednost={String(p.gratisPalacinki)}
                             jedinica={`vredi ${dinara(p.poklonjeno)} RSD iz menija`} />
                        <Kpi oznaka="puno kartica" vrednost={String(p.punihKartica)} jedinica="čeka da se iskoristi" />
                    </div>

                    <p className={styles.info}>
                        Nov gost je onaj kome je prva preuzeta porudžbina u ovom periodu. Vratio se ako je ponovo
                        naručio drugog dana ili kasnije, najviše {p.rokDana} dana posle prve.
                        {p.prerano > 0 && ` Za ${p.prerano} je još rano, pa nisu u procentu.`}
                    </p>
                    <p className={styles.info}>
                        Ovo pokazuje da li se gosti vraćaju, a ne da li je razlog baš kartica.
                    </p>
                </>
            )}

            {pravila && (
                <section style={{ marginTop: 34 }}>
                    <h2 className={styles.podnaslov}>Pravila</h2>
                    <div className={styles.kartica}>
                        <table className={styles.tabela}>
                            <tbody>
                                <tr>
                                    <td className={styles.td}>pečata za gratis palačinku</td>
                                    <td className={`${styles.td} ${styles.desno}`}><b>{pravila.pecataZaGratis}</b></td>
                                </tr>
                                <tr>
                                    <td className={styles.td}>porudžbina donosi pečat od</td>
                                    <td className={`${styles.td} ${styles.desno}`}><b>{dinara(pravila.minimalanIznos)} RSD</b></td>
                                </tr>
                                <tr>
                                    <td className={styles.td}>najskuplja gratis palačinka</td>
                                    <td className={`${styles.td} ${styles.desno}`}><b>{dinara(pravila.najvisaCena)} RSD</b></td>
                                </tr>
                            </tbody>
                        </table>
                    </div>
                </section>
            )}
        </div>
    );
}
