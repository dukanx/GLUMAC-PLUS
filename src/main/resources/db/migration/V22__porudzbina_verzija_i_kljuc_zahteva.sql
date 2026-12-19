-- Dve zaštite od istovremenih zahteva nad porudžbinom.
--
-- verzija: optimističko zaključavanje (@Version). Svaka izmena je uveća za 1, a
-- UPDATE traži verziju koju je pročitao. Ako ju je neko u međuvremenu promenio,
-- UPDATE ne pogodi nijedan red i aplikacija vrati 409 umesto da pregazi izmenu.
-- DEFAULT 0 daje vrednost postojećim porudžbinama.
--
-- kljuc_zahteva: UUID koji klijent pravi za jedan pokušaj naručivanja i šalje u
-- zaglavlju Idempotency-Key. Isti ključ stigao dvaput = ista porudžbina.
-- Sme da bude NULL (starije porudžbine i klijenti koji ga ne šalju).
ALTER TABLE porudzbine ADD COLUMN IF NOT EXISTS verzija BIGINT NOT NULL DEFAULT 0;
ALTER TABLE porudzbine ADD COLUMN IF NOT EXISTS kljuc_zahteva UUID;

-- Jedinstven po kupcu. Postgres NULL vrednosti ne smatra jednakim, pa
-- porudžbine bez ključa ne smetaju jedna drugoj.
CREATE UNIQUE INDEX IF NOT EXISTS uk_porudzbine_korisnik_kljuc
    ON porudzbine (korisnik_id, kljuc_zahteva);
