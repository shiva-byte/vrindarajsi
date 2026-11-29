ALTER TABLE payments
    ADD COLUMN amount_refunded_minor BIGINT NOT NULL DEFAULT 0 CHECK (amount_refunded_minor >= 0);

CREATE TABLE refunds (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id UUID NOT NULL REFERENCES orders(id),
    payment_id UUID NOT NULL REFERENCES payments(id),
    return_request_id UUID NOT NULL REFERENCES return_requests(id),
    provider VARCHAR(40) NOT NULL,
    provider_reference VARCHAR(160) UNIQUE,
    idempotency_key VARCHAR(120) NOT NULL UNIQUE,
    amount_minor BIGINT NOT NULL CHECK (amount_minor > 0),
    currency CHAR(3) NOT NULL,
    status VARCHAR(24) NOT NULL CHECK (status IN ('REQUESTED', 'PENDING', 'PROCESSED', 'FAILED', 'UNKNOWN')),
    final_for_return BOOLEAN NOT NULL DEFAULT FALSE,
    note VARCHAR(500),
    requested_by UUID REFERENCES app_users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX refunds_order_created_idx ON refunds(order_id, created_at DESC);
CREATE INDEX refunds_payment_status_idx ON refunds(payment_id, status);
CREATE INDEX refunds_return_idx ON refunds(return_request_id, created_at DESC);