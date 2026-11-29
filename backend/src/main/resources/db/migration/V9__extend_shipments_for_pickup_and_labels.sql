ALTER TABLE shipments
    ADD COLUMN provider_shipment_id VARCHAR(160),
    ADD COLUMN pickup_status VARCHAR(24) NOT NULL DEFAULT 'NOT_SCHEDULED',
    ADD COLUMN pickup_scheduled_at TIMESTAMPTZ,
    ADD COLUMN label_url TEXT;

CREATE INDEX shipments_provider_shipment_idx ON shipments(provider, provider_shipment_id);