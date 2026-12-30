/** Ispis datuma i iznosa zajednički za admin izveštaje. */

/** `yyyy-MM-dd` iz lokalnog datuma (ne preko ISO, da vremenska zona ne pomeri dan). */
export const uPolje = (d: Date) =>
    `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;

export const dinara = (n: number) => Math.round(n).toLocaleString('sr-RS');
