--liquibase formatted sql

--changeset prasadam:003-add-order-search-indexes
CREATE INDEX idx_orders_temple ON orders (temple_id, id);
CREATE INDEX idx_orders_temple_phone ON orders (temple_id, phone, id);
CREATE INDEX idx_orders_temple_date ON orders (temple_id, collection_date, id);
CREATE INDEX idx_orders_temple_status ON orders (temple_id, status, id);
CREATE INDEX idx_orders_temple_date_status ON orders (temple_id, collection_date, status, id);
--rollback DROP INDEX idx_orders_temple;
--rollback DROP INDEX idx_orders_temple_phone;
--rollback DROP INDEX idx_orders_temple_date;
--rollback DROP INDEX idx_orders_temple_status;
--rollback DROP INDEX idx_orders_temple_date_status;
