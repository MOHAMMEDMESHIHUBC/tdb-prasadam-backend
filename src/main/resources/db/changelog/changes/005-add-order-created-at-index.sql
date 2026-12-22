--liquibase formatted sql

--changeset prasadam:005-add-order-created-at-index
CREATE INDEX idx_orders_temple_created_at ON orders (temple_id, created_at);
--rollback DROP INDEX idx_orders_temple_created_at;
