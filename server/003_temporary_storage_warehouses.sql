BEGIN;

CREATE TABLE temporary_storage_warehouses (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name text NOT NULL CHECK (btrim(name) <> ''),
    address text,
    fk_post_code text,
    license_document_ref text,
    directions_file_ref text,
    directions_map_url text,
    contact_name text,
    contact_email text,
    contact_phone text,
    notes text
);

COMMIT;
