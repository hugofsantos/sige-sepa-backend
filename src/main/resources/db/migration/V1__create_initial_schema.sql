CREATE TABLE requesters (
    id UUID PRIMARY KEY,
    full_name VARCHAR(150) NOT NULL,
    affiliation VARCHAR(30) NOT NULL CHECK (affiliation IN (
        'ESTAGIARIO_4_ANO',
        'ESTAGIARIO_5_ANO',
        'EXTENSIONISTA',
        'TECNICO',
        'DOCENTE'
    )),
    regularity_status VARCHAR(20) NOT NULL DEFAULT 'REGULAR'
        CHECK (regularity_status IN ('REGULAR', 'PENDENTE')),
    regularity_exception BOOLEAN NOT NULL DEFAULT FALSE,
    exception_observation VARCHAR(500),
    CONSTRAINT chk_requesters_exception_observation CHECK (
        NOT regularity_exception
        OR (exception_observation IS NOT NULL AND BTRIM(exception_observation) <> '')
    )
);

CREATE TABLE rooms (
    id UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    category VARCHAR(20) NOT NULL CHECK (category IN ('ATENDIMENTO', 'COLETIVA'))
);

CREATE TABLE reservations (
    id UUID PRIMARY KEY,
    requester_id UUID NOT NULL REFERENCES requesters (id),
    affiliation VARCHAR(30) NOT NULL CHECK (affiliation IN (
        'ESTAGIARIO_4_ANO',
        'ESTAGIARIO_5_ANO',
        'EXTENSIONISTA',
        'TECNICO',
        'DOCENTE'
    )),
    attended_person_name VARCHAR(150) NOT NULL,
    room_id UUID NOT NULL REFERENCES rooms (id),
    reservation_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELED')),
    status_reason VARCHAR(500),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_reservations_time_range CHECK (end_time > start_time)
);

CREATE INDEX idx_reservations_room_date
    ON reservations (room_id, reservation_date);

CREATE INDEX idx_reservations_requester
    ON reservations (requester_id);

CREATE INDEX idx_reservations_attended_person_name
    ON reservations (attended_person_name);
