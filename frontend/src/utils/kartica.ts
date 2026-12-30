// Računica i tekstovi za pečat-karticu, bez React-a.
import type { KarticaPravila } from '../types/kartica';
import type { StavkaKorpe } from '../types/proizvod';
import type { StavkaZahtev } from '../api/porudzbine';

/** „1 pečat", „3 pečata", „5 pečata", „21 pečat". */
export function brojPecata(n: number): string {
    return `${n} ${n % 10 === 1 && n % 100 !== 11 ? 'pečat' : 'pečata'}`;
}

/**
 * Da li palačinka iz korpe sme da bude gratis. Gleda se cena same palačinke,
 * jer se dodaci plaćaju. Server proverava isto; ovo samo odlučuje da li gost
 * vidi dugme.
 */
export function mozeGratis(stavka: StavkaKorpe, pravila: KarticaPravila): boolean {
    return !!stavka.proizvod.palacinka && stavka.proizvod.cena <= pravila.najvisaCena;
}

/**
 * Stavke korpe u obliku za server. Gratis je tačno jedan komad, pa se od „3×
 * Nutela" odvaja: dve se plaćaju, a treća ide kao svoja stavka sa `gratis`.
 */
export function stavkeZaServer(korpa: StavkaKorpe[], gratisId: string | null): StavkaZahtev[] {
    return korpa.flatMap(stavka => {
        const red = (kolicina: number, gratis: boolean): StavkaZahtev => ({
            proizvodId: stavka.proizvod.id,
            kolicina,
            gratis,
            dodaci: stavka.dodaci.map(d => ({ proizvodId: d.proizvod.id, kolicina: d.kolicina })),
        });
        if (stavka.id !== gratisId) return [red(stavka.kolicina, false)];
        return stavka.kolicina > 1 ? [red(stavka.kolicina - 1, false), red(1, true)] : [red(1, true)];
    });
}
