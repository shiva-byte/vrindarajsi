CREATE TABLE coupon_scopes (
    coupon_id UUID NOT NULL REFERENCES coupons(id) ON DELETE CASCADE,
    category_id UUID REFERENCES categories(id) ON DELETE CASCADE,
    collection_id UUID REFERENCES collections(id) ON DELETE CASCADE,
    PRIMARY KEY (coupon_id, category_id, collection_id),
    CHECK (category_id IS NOT NULL OR collection_id IS NOT NULL)
);

CREATE TABLE coupon_redemptions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    coupon_id UUID NOT NULL REFERENCES coupons(id),
    order_id UUID NOT NULL UNIQUE REFERENCES orders(id),
    customer_id UUID REFERENCES app_users(id),
    discount_minor BIGINT NOT NULL CHECK (discount_minor >= 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);