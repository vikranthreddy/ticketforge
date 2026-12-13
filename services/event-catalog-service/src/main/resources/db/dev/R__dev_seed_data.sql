INSERT INTO venues (id, name, address, city, capacity) VALUES
  ('11111111-1111-1111-1111-111111111111', 'Forge Arena',      '1 Stadium Way',  'Austin',  20000),
  ('22222222-2222-2222-2222-222222222222', 'The Anvil Club',   '42 Main Street', 'Chicago',   800)
ON CONFLICT (id) DO NOTHING;   -- safe to run again

INSERT INTO events (id, venue_id, organizer_id, title, description, starts_at, ends_at, sale_starts_at, status) VALUES
  ('aaaaaaaa-0000-0000-0000-000000000001', '11111111-1111-1111-1111-111111111111', 'organizer',
   'Neon Nights Tour', 'Stadium show, expected flash-sale demand.',
   '2027-03-14 20:00+00', '2027-03-14 23:00+00', '2027-01-15 15:00+00', 'PUBLISHED'),
  ('aaaaaaaa-0000-0000-0000-000000000002', '22222222-2222-2222-2222-222222222222', 'organizer',
   'Late Jazz Session', 'Small club, quiet sale.',
   '2027-02-20 21:00+00', '2027-02-20 23:30+00', NULL, 'PUBLISHED'),
  ('aaaaaaaa-0000-0000-0000-000000000003', '11111111-1111-1111-1111-111111111111', 'organizer',
   'Unannounced Festival', 'Still a draft: must NOT appear in public lists.',
   '2027-06-01 12:00+00', '2027-06-03 23:00+00', NULL, 'DRAFT')
ON CONFLICT (id) DO NOTHING;