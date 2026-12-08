ALTER TABLE accounts
    DROP CONSTRAINT accounts_role_check,
    ADD CONSTRAINT chk_accounts_role
        CHECK (role IN ('REQUESTER', 'RECEPTIONIST', 'REGISTRAR', 'ADMIN'));
