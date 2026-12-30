-- Bodovi i nivoi odlaze: jedina pogodnost je pečat-kartica (V24).
-- Bodovi se ne prenose u pečate. Porudžbine sa starim popustom ostaju kakve
-- jesu, jer su iznosi upisani u samoj porudžbini.
--
-- VAŽNO: ovo briše podatke i ne može da se vrati novom migracijom. Pre
-- pokretanja na bazi sa pravim gostima napravi kopiju baze.

-- Tip notifikacije se u kodu čuva kao enum. Red sa vrednošću koje u enumu više
-- nema srušio bi čitanje svih notifikacija tog gosta, pa se prvo prebacuje.
UPDATE notifikacija SET tip = 'RUCNO' WHERE tip = 'LOYALTY_LEVEL_UP';

-- Prvo kolona, pa tabela: strani ključ na korisniku pokazuje na loyalty_program.
ALTER TABLE korisnik DROP COLUMN loyalty_program_id;
ALTER TABLE korisnik DROP COLUMN broj_bodova;
ALTER TABLE korisnik DROP COLUMN zadnja_upotreba_popusta;

DROP TABLE loyalty_program;
