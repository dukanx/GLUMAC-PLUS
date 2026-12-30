// Centralni domenski tip korisnika.
export interface Korisnik {
    id: number;
    ime: string;
    email: string;
    uloga?: string;
}
