CREATE TABLE accounts (
    id UUID PRIMARY KEY,
    email VARCHAR(254) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    role VARCHAR(20) NOT NULL CHECK (role IN ('REQUESTER', 'RECEPTIONIST', 'REGISTRAR')),
    active BOOLEAN NOT NULL DEFAULT TRUE
);

ALTER TABLE requesters
    ADD COLUMN account_id UUID;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM requesters) THEN
        RAISE EXCEPTION
            'Migration V2 requires every existing requester to be linked to an account before account_id becomes mandatory.';
    END IF;
END;
$$;

ALTER TABLE requesters
    ALTER COLUMN account_id SET NOT NULL,
    ADD CONSTRAINT uq_requesters_account_id UNIQUE (account_id),
    ADD CONSTRAINT fk_requesters_account_id
        FOREIGN KEY (account_id) REFERENCES accounts (id);
