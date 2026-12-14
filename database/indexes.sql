-- Grocery Inventory System - optional performance indexes (idempotent)
-- Usage:
--   mysql -u root -p glocery_inventory_db < database/indexes.sql
--
-- Hibernate creates primary keys, unique keys and foreign-key indexes.
-- These additional indexes speed up reporting, expiry checks and lists.

DROP PROCEDURE IF EXISTS add_index_if_missing;

DELIMITER //
CREATE PROCEDURE add_index_if_missing(
    IN p_table VARCHAR(64),
    IN p_index VARCHAR(64),
    IN p_columns VARCHAR(255)
)
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.STATISTICS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = p_table
          AND INDEX_NAME = p_index
    ) THEN
        SET @ddl = CONCAT('CREATE INDEX ', p_index, ' ON ', p_table, ' (', p_columns, ')');
        PREPARE stmt FROM @ddl;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END//
DELIMITER ;

CALL add_index_if_missing('sales', 'idx_sales_sold_at', 'sold_at');
CALL add_index_if_missing('stock_batches', 'idx_batches_expiry', 'expiration_date, quantity_remaining');
CALL add_index_if_missing('stock_batches', 'idx_batches_received_at', 'received_at');
CALL add_index_if_missing('stock_movements', 'idx_movements_date', 'movement_date');
CALL add_index_if_missing('notifications', 'idx_notifications_read_created', 'is_read, created_at');
CALL add_index_if_missing('notifications', 'idx_notifications_created_at', 'created_at');
CALL add_index_if_missing('products', 'idx_products_stock_qty', 'stock_quantity');
CALL add_index_if_missing('products', 'idx_products_status', 'status');
CALL add_index_if_missing('products', 'idx_products_created_at', 'created_at');
CALL add_index_if_missing('categories', 'idx_categories_created_at', 'created_at');
CALL add_index_if_missing('suppliers', 'idx_suppliers_created_at', 'created_at');
CALL add_index_if_missing('users', 'idx_users_role_status', 'role, status');

DROP PROCEDURE IF EXISTS add_index_if_missing;

SELECT TABLE_NAME, INDEX_NAME, GROUP_CONCAT(COLUMN_NAME ORDER BY SEQ_IN_INDEX) AS columns
FROM information_schema.STATISTICS
WHERE TABLE_SCHEMA = DATABASE()
GROUP BY TABLE_NAME, INDEX_NAME
ORDER BY TABLE_NAME, INDEX_NAME;
