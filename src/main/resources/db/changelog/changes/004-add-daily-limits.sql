--liquibase formatted sql

--changeset prasadam:004-add-item-daily-limit
ALTER TABLE items ADD COLUMN daily_limit INT;
ALTER TABLE items ADD CONSTRAINT ck_items_daily_limit CHECK (daily_limit > 0);
--rollback ALTER TABLE items DROP CONSTRAINT ck_items_daily_limit;
--rollback ALTER TABLE items DROP COLUMN daily_limit;
