--liquibase formatted sql

--changeset prasadam:004-add-item-daily-limit
ALTER TABLE items ADD COLUMN daily_limit INT;
ALTER TABLE items ADD CONSTRAINT ck_items_daily_limit CHECK (daily_limit > 0);
--rollback ALTER TABLE items DROP CONSTRAINT ck_items_daily_limit;
--rollback ALTER TABLE items DROP COLUMN daily_limit;

--changeset prasadam:004-create-item-daily-usage
CREATE TABLE item_daily_usage (
    item_id         BIGINT NOT NULL,
    collection_date DATE   NOT NULL,
    reserved        BIGINT NOT NULL,
    CONSTRAINT pk_item_daily_usage PRIMARY KEY (item_id, collection_date),
    CONSTRAINT fk_item_daily_usage_item FOREIGN KEY (item_id) REFERENCES items (id),
    CONSTRAINT ck_item_daily_usage_reserved CHECK (reserved >= 0)
);
--rollback DROP TABLE item_daily_usage;

--changeset prasadam:004-count-existing-orders
INSERT INTO item_daily_usage (item_id, collection_date, reserved)
SELECT l.item_id, o.collection_date, SUM(l.quantity)
FROM orders o
JOIN order_lines l ON l.order_id = o.id
WHERE o.status = 'PLACED'
GROUP BY l.item_id, o.collection_date;
--rollback DELETE FROM item_daily_usage;
