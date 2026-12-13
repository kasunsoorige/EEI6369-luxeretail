-- Stock per product. product_id refers to a product in the PRODUCT service's
-- database, so there is no foreign key here: each service owns its own data.
-- The CHECK constraints are a last line of defence: the database itself
-- refuses any update that would make stock negative (no overselling, ever).
CREATE TABLE stock (
    product_id BIGINT  PRIMARY KEY,
    available  INTEGER NOT NULL CHECK (available >= 0),
    reserved   INTEGER NOT NULL CHECK (reserved >= 0)
);
