CREATE TABLE store_settings (
    id SMALLINT PRIMARY KEY DEFAULT 1 CHECK (id = 1),
    currency CHAR(3),
    tax_rate_basis_points INTEGER CHECK (tax_rate_basis_points >= 0 AND tax_rate_basis_points <= 10000),
    prices_include_tax BOOLEAN,
    flat_shipping_minor BIGINT CHECK (flat_shipping_minor >= 0),
    return_window_days INTEGER CHECK (return_window_days > 0),
    checkout_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    updated_by UUID REFERENCES app_users(id),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO store_settings (id, checkout_enabled) VALUES (1, FALSE);