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

export interface Kartica {
    /** Pečati na kartici koja se trenutno puni. */
    pecata: number;
    pecataZaGratis: number;
    /** Koliko punih kartica čeka da se iskoristi. */
    gratisPalacinki: number;
}
