INSERT INTO rooms (id, name, category)
VALUES
    (gen_random_uuid(), 'SALA INFANTIL 1', 'INFANTIL'),
    (gen_random_uuid(), 'SALA INFANTIL 2', 'INFANTIL'),
    (gen_random_uuid(), 'SALA ADULTA 1', 'ADULTA'),
    (gen_random_uuid(), 'SALA ADULTA 2', 'ADULTA'),
    (gen_random_uuid(), 'SALA ADULTA 3', 'ADULTA'),
    (gen_random_uuid(), 'SALA ADULTA 4', 'ADULTA'),
    (gen_random_uuid(), 'SALA ADULTA 5', 'ADULTA'),
    (gen_random_uuid(), 'SALA ADULTA 6', 'ADULTA'),
    (gen_random_uuid(), 'SALA ADULTA 7', 'ADULTA'),
    (gen_random_uuid(), 'SALA ADULTA 8', 'ADULTA'),
    (gen_random_uuid(), 'SALA ADULTA 9', 'ADULTA'),
    (gen_random_uuid(), 'SALA COLETIVA 1', 'COLETIVA'),
    (gen_random_uuid(), 'SALA COLETIVA 2', 'COLETIVA'),
    (gen_random_uuid(), 'SALA COLETIVA 3', 'COLETIVA'),
    (gen_random_uuid(), 'SALA COLETIVA 4', 'COLETIVA'),
    (gen_random_uuid(), 'SALA COLETIVA 5', 'COLETIVA')
ON CONFLICT DO NOTHING;
