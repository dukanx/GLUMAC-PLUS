-- Polje Korisnik.zadnjaUpotrebaPopusta postoji u entitetu od commita b6d9194,
-- ali nijedna migracija ne pravi tu kolonu. Na Neonu ona postoji (napravio ju je
-- Hibernate dok je ddl-auto bio "update"), a na novoj, praznoj bazi ne postoji,
-- pa bi aplikacija pala pri pokretanju (ddl-auto=validate). Otkrio ju je
-- integracioni test koji diže bazu od nule.
--
-- IF NOT EXISTS: na Neonu kolona već postoji i migracija tamo ne sme da padne.
ALTER TABLE korisnik ADD COLUMN IF NOT EXISTS zadnja_upotreba_popusta TIMESTAMP(6);
