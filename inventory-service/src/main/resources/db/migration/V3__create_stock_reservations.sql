CREATE TABLE stock_reservations (
    order_id BIGINT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    quantity INTEGER NOT NULL CHECK (quantity > 0),

    status VARCHAR(20) NOT NULL
        CHECK (status IN ('RESERVED', 'CONFIRMED', 'RELEASED')),

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_stock_reservations_product_id
    ON stock_reservations(product_id);