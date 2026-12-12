-- Tables for the refund feature.
-- The app creates these tables by itself the first time they are needed,
-- so you only need this file if you want to create them by hand.

-- One row for each item of a refund (a refund with 2 items has 2 rows with the same refund_id).
CREATE TABLE IF NOT EXISTS refunds (
    refund_id        INT           NOT NULL,
    order_id         INT           NOT NULL,
    order_created_at DATETIME      NOT NULL,  -- with order_id, it finds the right order
    item_name        VARCHAR(150)  NOT NULL,
    quantity         INT           NOT NULL,
    amount           DECIMAL(10,2) NOT NULL,  -- money given back, tax included
    reason           VARCHAR(255)  NOT NULL,
    requested_by     VARCHAR(100)  NOT NULL,  -- the cafe staff
    approved_by      VARCHAR(100)  NOT NULL,  -- the manager whose code was typed
    refunded_at      DATETIME      NOT NULL,
    PRIMARY KEY (refund_id, item_name)
);

-- The manager codes (only the hash is saved, never the real code).
CREATE TABLE IF NOT EXISTS manager_codes (
    user_id   VARCHAR(50)  NOT NULL PRIMARY KEY,
    code_hash VARCHAR(255) NOT NULL
);
