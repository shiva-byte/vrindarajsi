ALTER TABLE product_variants
    ALTER COLUMN currency TYPE VARCHAR(3)
    USING rtrim(currency)::VARCHAR(3);

ALTER TABLE orders
    ALTER COLUMN currency TYPE VARCHAR(3)
    USING rtrim(currency)::VARCHAR(3);

ALTER TABLE payments
    ALTER COLUMN currency TYPE VARCHAR(3)
    USING rtrim(currency)::VARCHAR(3);

ALTER TABLE store_settings
    ALTER COLUMN currency TYPE VARCHAR(3)
    USING rtrim(currency)::VARCHAR(3);

ALTER TABLE refunds
    ALTER COLUMN currency TYPE VARCHAR(3)
    USING rtrim(currency)::VARCHAR(3);