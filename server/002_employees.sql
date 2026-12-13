BEGIN;

CREATE TABLE employees (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name text NOT NULL CHECK (btrim(full_name) <> ''),
    position text,
    photo_ref text,
    birth_date date,
    email text,
    phone text,
    access_level text
);

COMMENT ON COLUMN employees.photo_ref IS 'Optional photo reference; storage format is not defined yet.';
COMMENT ON COLUMN employees.access_level IS 'Reserved for a future authorization model.';

COMMIT;
