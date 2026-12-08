DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM rooms WHERE category = 'ATENDIMENTO') THEN
        RAISE EXCEPTION
            'Classify existing ATENDIMENTO rooms as INFANTIL or ADULTA before applying migration V3.';
    END IF;
END;
$$;

ALTER TABLE rooms
    DROP CONSTRAINT rooms_category_check,
    ADD CONSTRAINT chk_rooms_category
        CHECK (category IN ('INFANTIL', 'ADULTA', 'COLETIVA'));
