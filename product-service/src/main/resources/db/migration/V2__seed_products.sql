-- Sample products for the flash sale. On a fresh database they get ids 1, 2, 3,
-- which match the stock rows in the Inventory Service's database.
INSERT INTO products (name, description, price) VALUES
    ('Galaxy Phone',        'Flagship smartphone, 256GB',      250000.00),
    ('Wireless Headphones', 'Noise-cancelling headphones',      15000.00),
    ('Smart Watch',         'Fitness and heart-rate tracking',  45000.00);
