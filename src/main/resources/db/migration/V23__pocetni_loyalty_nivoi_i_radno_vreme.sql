-- Početni podaci bez kojih produkciona baza ne radi.
--
-- Do sada ih je pravio samo DataSeeder, koji radi u profilu "dev". Na novoj
-- bazi u prod profilu registracija bi pala sa greškom 500 ("Loyalty program
-- 'Nova zvezda' ne postoji"), a prazno radno vreme aplikacija tumači kao
-- "otvoreno 0-24".
--
-- Svaki INSERT proverava da li red već postoji (WHERE NOT EXISTS), jer na Neon
-- bazi za razvoj DataSeeder je ove redove već napravio, i migracija tamo ne sme
-- da ih udvostruči.

-- Loyalty nivoi: isti kao u DataSeederu. Kad promeniš loyalty program, menjaj
-- ih novom migracijom, ne ovom (Flyway pamti da je ova već izvršena).
INSERT INTO loyalty_program (nivo, popust, prag_bodova)
SELECT v.nivo, v.popust, v.prag_bodova
FROM (VALUES
    ('Nova zvezda',         0.0,    0),
    ('Epizodista',          5.0,  100),
    ('Glavna uloga',       10.0,  500),
    ('Oscar za palačinke', 20.0, 1000)
) AS v(nivo, popust, prag_bodova)
WHERE NOT EXISTS (SELECT 1 FROM loyalty_program lp WHERE lp.nivo = v.nivo);

-- Radno vreme: isto kao u DataSeederu, i samo ako tabela nema nijedan red, da
-- ne pregazi radno vreme koje je neko već podesio u admin panelu.
-- Proveri sate pre puštanja i promeni ih u admin panelu ako nisu tačni.
INSERT INTO radno_vreme (dan, od_vremena, do_vremena, aktivno)
SELECT v.dan, v.od::TIME, v.do_::TIME, TRUE
FROM (VALUES
    ('PONEDELJAK', '08:00', '23:30'),
    ('UTORAK',     '08:00', '23:30'),
    ('SREDA',      '08:00', '23:30'),
    ('CETVRTAK',   '08:00', '23:30'),
    ('PETAK',      '08:00', '23:30'),
    ('SUBOTA',     '13:00', '23:59'),
    ('NEDELJA',    '13:00', '23:00')
) AS v(dan, od, do_)
WHERE NOT EXISTS (SELECT 1 FROM radno_vreme);
