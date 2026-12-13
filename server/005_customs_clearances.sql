BEGIN;

CREATE TABLE customs_clearances (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    clearance_date date NOT NULL,
    recipient_id bigint NOT NULL REFERENCES clients (id),
    goods_category text,
    waybill_number text,
    goods_description text,
    transport_mode text CHECK (transport_mode IN ('road', 'sea', 'rail', 'air')),
    status text,
    submitted_on date,
    released_on date,
    clearance_location_id bigint REFERENCES customs_clearance_locations (id),
    warehouse_id bigint REFERENCES temporary_storage_warehouses (id)
);

CREATE TABLE customs_clearance_vehicles (
    clearance_id bigint NOT NULL REFERENCES customs_clearances (id) ON DELETE CASCADE,
    vehicle_number text NOT NULL CHECK (btrim(vehicle_number) <> ''),
    PRIMARY KEY (clearance_id, vehicle_number)
);

CREATE TABLE customs_clearance_declarations (
    clearance_id bigint NOT NULL REFERENCES customs_clearances (id) ON DELETE CASCADE,
    declaration_number text NOT NULL CHECK (btrim(declaration_number) <> ''),
    PRIMARY KEY (clearance_id, declaration_number)
);

CREATE INDEX customs_clearances_recipient_id_idx ON customs_clearances (recipient_id);
CREATE INDEX customs_clearances_location_id_idx ON customs_clearances (clearance_location_id);
CREATE INDEX customs_clearances_warehouse_id_idx ON customs_clearances (warehouse_id);

CREATE VIEW customs_clearance_summary AS
SELECT
    clearance.id,
    clearance.clearance_date,
    clearance.recipient_id,
    recipient.name AS recipient_name,
    recipient.inn AS recipient_inn,
    clearance.goods_category,
    clearance.waybill_number,
    COALESCE(vehicles.numbers, ARRAY[]::text[]) AS vehicle_numbers,
    clearance.goods_description,
    clearance.transport_mode,
    COALESCE(declarations.numbers, ARRAY[]::text[]) AS declaration_numbers,
    COALESCE(declarations.total, 0) AS declaration_count,
    clearance.status,
    clearance.submitted_on,
    clearance.released_on,
    clearance.clearance_location_id,
    location.post_name AS clearance_location_name,
    clearance.warehouse_id,
    warehouse.name AS warehouse_name
FROM customs_clearances AS clearance
JOIN clients AS recipient ON recipient.id = clearance.recipient_id
LEFT JOIN customs_clearance_locations AS location ON location.id = clearance.clearance_location_id
LEFT JOIN temporary_storage_warehouses AS warehouse ON warehouse.id = clearance.warehouse_id
LEFT JOIN (
    SELECT clearance_id, array_agg(vehicle_number ORDER BY vehicle_number) AS numbers
    FROM customs_clearance_vehicles
    GROUP BY clearance_id
) AS vehicles ON vehicles.clearance_id = clearance.id
LEFT JOIN (
    SELECT clearance_id, array_agg(declaration_number ORDER BY declaration_number) AS numbers, count(*) AS total
    FROM customs_clearance_declarations
    GROUP BY clearance_id
) AS declarations ON declarations.clearance_id = clearance.id;

COMMIT;
