-- Seed-Daten fuer dev und test (Issue #20). Alle Datumswerte relativ zu CURRENT_DATE.
-- Feste IDs, danach werden die Identity-Sequenzen am Ende neu gesetzt.

-- Tarife: 1 Basic (alt, 25 EUR) und 2 Basic (neu, 30 EUR) nebeneinander, 5 ist deaktiviert (nur historisch verwendet)
INSERT INTO gymflow.membership_plan (id, name, monthly_price, description, active) VALUES
 (1, 'Basic (alt)', 25.00, 'Alter Basic-Tarif, nur noch fuer Bestandskunden', true),
 (2, 'Basic', 30.00, 'Zugang zum Studio und zu den Kursen', true),
 (3, 'Premium', 50.00, 'Studio, Kurse, Sauna und Getraenke', true),
 (4, 'Student', 20.00, 'Ermaessigter Tarif mit Studentenausweis', true),
 (5, 'Probe-Abo', 15.00, 'Auslaufender Aktionstarif', false);

-- Personen: Trainer (IDs 1-4, Karl ist deaktiviert) und Mitglieder (IDs 11-19, Felix ist deaktiviert)
INSERT INTO gymflow.person (id, first_name, last_name, email, birth_date, active) VALUES
 (1, 'Lisa', 'Sommer', 'lisa.sommer@gymflow.at', DATE '1990-03-14', true),
 (2, 'Marco', 'Rossi', 'marco.rossi@gymflow.at', DATE '1988-07-02', true),
 (3, 'Nina', 'Falk', 'nina.falk@gymflow.at', DATE '1993-11-23', true),
 (4, 'Karl', 'Alt', 'karl.alt@gymflow.at', DATE '1975-05-30', false),
 (11, 'Anna', 'Berger', 'anna.berger@example.at', DATE '1995-02-11', true),
 (12, 'Ben', 'Huber', 'ben.huber@example.at', DATE '1992-09-05', true),
 (13, 'Clara', 'Wagner', 'clara.wagner@example.at', DATE '2001-06-18', true),
 (14, 'David', 'Gruber', 'david.gruber@example.at', DATE '1985-12-01', true),
 (15, 'Eva', 'Lang', 'eva.lang@example.at', DATE '1998-04-27', true),
 (16, 'Felix', 'Moser', 'felix.moser@example.at', DATE '1990-08-09', false),
 (17, 'Gina', 'Pichler', 'gina.pichler@example.at', DATE '2000-01-15', true),
 (18, 'Hans', 'Winter', 'hans.winter@example.at', DATE '1970-10-20', true),
 (19, 'Ida', 'Kern', 'ida.kern@example.at', DATE '1997-03-03', true);

INSERT INTO gymflow.trainer (id, specialization) VALUES
 (1, 'Yoga und Pilates'),
 (2, 'Spinning und HIIT'),
 (3, 'Zumba'),
 (4, 'Yoga');

INSERT INTO gymflow.member (id, member_number, join_date) VALUES
 (11, 'M-00001', (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-6 month')::date),
 (12, 'M-00002', (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-4 month')::date),
 (13, 'M-00003', (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-1 month')::date + 14),
 (14, 'M-00004', (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-3 month')::date),
 (15, 'M-00005', (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-10 month')::date),
 (16, 'M-00006', (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-8 month')::date),
 (17, 'M-00007', (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-1 month')::date),
 (18, 'M-00008', (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-12 month')::date),
 (19, 'M-00009', (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-3 month')::date);

-- Raeume (5 hat nie Termine und ist deshalb immer frei) und Kurse
INSERT INTO gymflow.room (id, name, capacity) VALUES
 (1, 'Studio A', 20),
 (2, 'Studio B', 12),
 (3, 'Spinning-Raum', 15),
 (4, 'Yoga-Raum', 10),
 (5, 'Kraftraum', 40);

INSERT INTO gymflow.course (id, name, description, duration_minutes) VALUES
 (1, 'Yoga', 'Sanftes Yoga fuer alle Level', 60),
 (2, 'Spinning', 'Ausdauertraining auf dem Bike', 45),
 (3, 'Pilates', 'Kraeftigung der Koerpermitte', 55),
 (4, 'HIIT', 'Hochintensives Intervalltraining', 30),
 (5, 'Zumba', 'Tanzen zu lateinamerikanischer Musik', 60);

-- Vertraege: 1 Anna (aktiv), 2 Ben (Tarifwechsel), 3 Clara (Beginn mitten im Monat), 4 David, 5 Eva (gekuendigt, beendet),
--           6 Felix (gekuendigt, beendet, deaktivierter Tarif), 7 Hans (alter Tarif), 8 Ida (gekuendigt, endet erst naechsten Monat)
INSERT INTO gymflow.contract (id, member_id, plan_id, start_date, end_date, status) VALUES
 (1, 11, 2, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-6 month')::date, NULL, 'ACTIVE'),
 (2, 12, 3, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-4 month')::date, NULL, 'ACTIVE'),
 (3, 13, 4, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-1 month')::date + 14, NULL, 'ACTIVE'),
 (4, 14, 3, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-3 month')::date, NULL, 'ACTIVE'),
 (5, 15, 1, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-10 month')::date, ((date_trunc('month', CURRENT_DATE)::date + INTERVAL '-2 month')::date - 1), 'CANCELLED'),
 (6, 16, 5, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-8 month')::date, ((date_trunc('month', CURRENT_DATE)::date + INTERVAL '-4 month')::date - 1), 'CANCELLED'),
 (7, 18, 1, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-12 month')::date, NULL, 'ACTIVE'),
 (8, 19, 2, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-3 month')::date, ((date_trunc('month', CURRENT_DATE)::date + INTERVAL '2 month')::date - 1), 'CANCELLED');

-- Tarifzeitraeume: je Vertrag lueckenlos und ohne Ueberschneidung (valid_to einschliesslich, NULL = unbefristet)
INSERT INTO gymflow.contract_plan_period (contract_id, plan_id, valid_from, valid_to) VALUES
 (1, 2, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-6 month')::date, NULL),
 (2, 2, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-4 month')::date, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-1 month')::date),
 (2, 3, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '0 month')::date, NULL),
 (3, 4, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-1 month')::date, NULL),
 (4, 3, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-3 month')::date, NULL),
 (5, 1, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-10 month')::date, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-3 month')::date),
 (6, 5, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-8 month')::date, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-5 month')::date),
 (7, 1, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-12 month')::date, NULL),
 (8, 2, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-3 month')::date, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '1 month')::date);

-- Zahlungen: billing_month = Abrechnungsmonat, plan_id = Tarif dieses Monats
-- Anna: alle Vormonate bezahlt, aktueller Monat offen (OFFEN)
INSERT INTO gymflow.payment (amount, payment_date, billing_month, method, status, contract_id, plan_id)
SELECT 30.00, g::date + 4, g::date, 'CARD', 'BOOKED', 1, 2
FROM generate_series((date_trunc('month', CURRENT_DATE)::date + INTERVAL '-6 month')::date::timestamp, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-1 month')::date::timestamp, INTERVAL '1 month') AS g;
-- Ben: Basic bis Vormonat, Premium ab aktuellem Monat; Vormonatsrate (Basic) erst heute bezahlt, aktueller Monat teilbezahlt
INSERT INTO gymflow.payment (amount, payment_date, billing_month, method, status, contract_id, plan_id)
SELECT 30.00, g::date + 4, g::date, 'CARD', 'BOOKED', 2, 2
FROM generate_series((date_trunc('month', CURRENT_DATE)::date + INTERVAL '-4 month')::date::timestamp, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-2 month')::date::timestamp, INTERVAL '1 month') AS g;
INSERT INTO gymflow.payment (amount, payment_date, billing_month, method, status, contract_id, plan_id)
VALUES (30.00, CURRENT_DATE, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-1 month')::date, 'CARD', 'BOOKED', 2, 2);
INSERT INTO gymflow.payment (amount, payment_date, billing_month, method, status, contract_id, plan_id)
VALUES (20.00, CURRENT_DATE, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '0 month')::date, 'CARD', 'BOOKED', 2, 3);
-- Clara: Beginn mitten im Vormonat (voller Beitrag 20), nur Teilzahlung 10 -> Rest ueberfaellig; aktueller Monat offen
INSERT INTO gymflow.payment (amount, payment_date, billing_month, method, status, contract_id, plan_id)
VALUES (10.00, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-1 month')::date + 15, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-1 month')::date, 'CASH', 'BOOKED', 3, 4);
-- David: alles bezahlt; Vormonat enthaelt zusaetzlich eine stornierte Zahlung
INSERT INTO gymflow.payment (amount, payment_date, billing_month, method, status, contract_id, plan_id)
SELECT 50.00, g::date + 4, g::date, 'CARD', 'BOOKED', 4, 3
FROM generate_series((date_trunc('month', CURRENT_DATE)::date + INTERVAL '-3 month')::date::timestamp, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-2 month')::date::timestamp, INTERVAL '1 month') AS g;
INSERT INTO gymflow.payment (amount, payment_date, billing_month, method, status, cancelled_at, contract_id, plan_id) VALUES
 (50.00, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-1 month')::date + 2, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-1 month')::date, 'CASH', 'CANCELLED', (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-1 month')::date + 3, 4, 3),
 (50.00, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-1 month')::date + 3, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-1 month')::date, 'BANK_TRANSFER', 'BOOKED', NULL, 4, 3);
INSERT INTO gymflow.payment (amount, payment_date, billing_month, method, status, contract_id, plan_id)
VALUES (50.00, CURRENT_DATE, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '0 month')::date, 'BANK_TRANSFER', 'BOOKED', 4, 3);
-- Eva, Felix: abgeschlossene, gekuendigte Vertraege mit vollstaendiger Zahlungshistorie
INSERT INTO gymflow.payment (amount, payment_date, billing_month, method, status, contract_id, plan_id)
SELECT 25.00, g::date + 4, g::date, 'CARD', 'BOOKED', 5, 1
FROM generate_series((date_trunc('month', CURRENT_DATE)::date + INTERVAL '-10 month')::date::timestamp, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-3 month')::date::timestamp, INTERVAL '1 month') AS g;
INSERT INTO gymflow.payment (amount, payment_date, billing_month, method, status, contract_id, plan_id)
SELECT 15.00, g::date + 4, g::date, 'CASH', 'BOOKED', 6, 5
FROM generate_series((date_trunc('month', CURRENT_DATE)::date + INTERVAL '-8 month')::date::timestamp, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-5 month')::date::timestamp, INTERVAL '1 month') AS g;
-- Hans: Bestandskunde mit altem Tarif, alles bezahlt; Ida: gekuendigt zum Ende des naechsten Monats, alles bezahlt
INSERT INTO gymflow.payment (amount, payment_date, billing_month, method, status, contract_id, plan_id)
SELECT 25.00, g::date + 4, g::date, 'BANK_TRANSFER', 'BOOKED', 7, 1
FROM generate_series((date_trunc('month', CURRENT_DATE)::date + INTERVAL '-12 month')::date::timestamp, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-1 month')::date::timestamp, INTERVAL '1 month') AS g;
INSERT INTO gymflow.payment (amount, payment_date, billing_month, method, status, contract_id, plan_id)
VALUES (25.00, CURRENT_DATE, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '0 month')::date, 'BANK_TRANSFER', 'BOOKED', 7, 1);
INSERT INTO gymflow.payment (amount, payment_date, billing_month, method, status, contract_id, plan_id)
SELECT 30.00, g::date + 4, g::date, 'CARD', 'BOOKED', 8, 2
FROM generate_series((date_trunc('month', CURRENT_DATE)::date + INTERVAL '-3 month')::date::timestamp, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '-1 month')::date::timestamp, INTERVAL '1 month') AS g;
INSERT INTO gymflow.payment (amount, payment_date, billing_month, method, status, contract_id, plan_id)
VALUES (30.00, CURRENT_DATE, (date_trunc('month', CURRENT_DATE)::date + INTERVAL '0 month')::date, 'CARD', 'BOOKED', 8, 2);

-- Kurstermine: 1-6 laufende Woche (3 ist voll), 7-11 naechste Woche, 12-13 vergangene Termine
INSERT INTO gymflow.course_session (id, course_id, trainer_id, room_id, start_time, end_time, max_participants) VALUES
 (1, 1, 1, 4, (date_trunc('week', CURRENT_DATE)::date + 1 + TIME '18:00'), (date_trunc('week', CURRENT_DATE)::date + 1 + TIME '19:00'), 10),
 (2, 2, 2, 3, (date_trunc('week', CURRENT_DATE)::date + 2 + TIME '07:00'), (date_trunc('week', CURRENT_DATE)::date + 2 + TIME '07:45'), 12),
 (3, 3, 1, 2, (date_trunc('week', CURRENT_DATE)::date + 2 + TIME '18:30'), (date_trunc('week', CURRENT_DATE)::date + 2 + TIME '19:25'), 3),
 (4, 4, 2, 1, (date_trunc('week', CURRENT_DATE)::date + 3 + TIME '19:00'), (date_trunc('week', CURRENT_DATE)::date + 3 + TIME '19:30'), 20),
 (5, 5, 3, 1, (date_trunc('week', CURRENT_DATE)::date + 4 + TIME '17:30'), (date_trunc('week', CURRENT_DATE)::date + 4 + TIME '18:30'), 15),
 (6, 1, 1, 4, (date_trunc('week', CURRENT_DATE)::date + 5 + TIME '10:00'), (date_trunc('week', CURRENT_DATE)::date + 5 + TIME '11:00'), 10),
 (7, 2, 2, 3, (date_trunc('week', CURRENT_DATE)::date + 8 + TIME '07:00'), (date_trunc('week', CURRENT_DATE)::date + 8 + TIME '07:45'), 12),
 (8, 3, 1, 2, (date_trunc('week', CURRENT_DATE)::date + 9 + TIME '18:30'), (date_trunc('week', CURRENT_DATE)::date + 9 + TIME '19:25'), 12),
 (9, 5, 3, 1, (date_trunc('week', CURRENT_DATE)::date + 10 + TIME '17:30'), (date_trunc('week', CURRENT_DATE)::date + 10 + TIME '18:30'), 15),
 (10, 4, 2, 1, (date_trunc('week', CURRENT_DATE)::date + 11 + TIME '19:00'), (date_trunc('week', CURRENT_DATE)::date + 11 + TIME '19:30'), 20),
 (11, 1, 1, 4, (date_trunc('week', CURRENT_DATE)::date + 12 + TIME '10:00'), (date_trunc('week', CURRENT_DATE)::date + 12 + TIME '11:00'), 10),
 (12, 1, 4, 4, ((date_trunc('month', CURRENT_DATE)::date + INTERVAL '-6 month')::date + 3 + TIME '18:00'), ((date_trunc('month', CURRENT_DATE)::date + INTERVAL '-6 month')::date + 3 + TIME '19:00'), 10),
 (13, 2, 2, 3, ((date_trunc('month', CURRENT_DATE)::date + INTERVAL '-4 month')::date + 10 + TIME '07:00'), ((date_trunc('month', CURRENT_DATE)::date + INTERVAL '-4 month')::date + 10 + TIME '07:45'), 12);

-- Anmeldungen (enrolled_at: 2 Tage vor dem Termin, aber nie in der Zukunft)
INSERT INTO gymflow.enrollment (member_id, session_id, enrolled_at)
SELECT v.member_id, v.session_id, LEAST(s.start_time - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '1 hour')
FROM (VALUES (11,1),(12,1),(11,2),(14,2),(18,2),(11,3),(12,3),(13,3),(14,4),(12,5),(13,5),(19,5),(18,5),(13,6),(11,7),(12,7),(19,8),(14,9),(18,9),(16,12),(18,12),(11,12),(15,13),(11,13),(18,13)) AS v(member_id, session_id)
JOIN gymflow.course_session s ON s.id = v.session_id;

-- Identity-Sequenzen hinter die vergebenen IDs setzen, damit neue Datensaetze ueber die API keine Schluesselkollision ausloesen
SELECT setval(pg_get_serial_sequence('gymflow.membership_plan', 'id'), (SELECT COALESCE(MAX(id), 0) + 1 FROM gymflow.membership_plan), false);
SELECT setval(pg_get_serial_sequence('gymflow.person', 'id'), (SELECT COALESCE(MAX(id), 0) + 1 FROM gymflow.person), false);
SELECT setval(pg_get_serial_sequence('gymflow.room', 'id'), (SELECT COALESCE(MAX(id), 0) + 1 FROM gymflow.room), false);
SELECT setval(pg_get_serial_sequence('gymflow.course', 'id'), (SELECT COALESCE(MAX(id), 0) + 1 FROM gymflow.course), false);
SELECT setval(pg_get_serial_sequence('gymflow.contract', 'id'), (SELECT COALESCE(MAX(id), 0) + 1 FROM gymflow.contract), false);
SELECT setval(pg_get_serial_sequence('gymflow.payment', 'id'), (SELECT COALESCE(MAX(id), 0) + 1 FROM gymflow.payment), false);
SELECT setval(pg_get_serial_sequence('gymflow.course_session', 'id'), (SELECT COALESCE(MAX(id), 0) + 1 FROM gymflow.course_session), false);
