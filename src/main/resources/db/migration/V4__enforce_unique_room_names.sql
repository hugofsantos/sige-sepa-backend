DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM rooms
        GROUP BY LOWER(BTRIM(name))
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION
            'Resolve duplicate room names (ignoring case and surrounding spaces) before applying migration V4.';
    END IF;
END;
$$;

CREATE UNIQUE INDEX uq_rooms_normalized_name
    ON rooms (LOWER(BTRIM(name)));
