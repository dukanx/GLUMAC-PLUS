// Pečat-kartica: pravila (ista za sve) i stanje kartice jednog gosta.

/** Pravila stižu sa servera (application.properties), pa ovde nema nijednog broja. */
export interface KarticaPravila {
    /** Koliko pečata donosi jednu gratis palačinku. */
    pecataZaGratis: number;
    /** Najmanji plaćen iznos porudžbine koji donosi pečat, u dinarima. */
    minimalanIznos: number;
    /** Najviša cena palačinke koja može da bude gratis, u dinarima. */
    najvisaCena: number;
}

/** Slobodni pečati jednog gosta, za admin spisak. */
export interface PecatiGosta {
    korisnikId: number;
    pecata: number;
}

/** Kako kartica radi u periodu (admin). */
export interface KarticaPregled {
    /** Gosti čija je prva porudžbina u periodu, a rok za povratak je prošao. */
    prviPut: number;
    /** Koliko njih je naručilo ponovo, drugog dana ili kasnije, u roku. */
    vratiliSe: number;
    /** Gosti kojima rok još traje, pa se ne računaju u procenat. */
    prerano: number;
    rokDana: number;
    pecata: number;
    gratisPalacinki: number;
    poklonjeno: number;
    /** Pune kartice koje trenutno čekaju, bez obzira na period. */
    punihKartica: number;
}

export interface Kartica {
    /** Pečati na kartici koja se trenutno puni. */
    pecata: number;
    pecataZaGratis: number;
    /** Koliko punih kartica čeka da se iskoristi. */
    gratisPalacinki: number;
}
