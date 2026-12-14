BEGIN;

CREATE TABLE customs_clearance_locations (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    post_name text NOT NULL CHECK (btrim(post_name) <> ''),
    post_code text,
    post_address text
);

COMMIT;
