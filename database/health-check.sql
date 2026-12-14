-- Grocery Inventory System - database health check (read-only)
-- Usage:
--   mysql -u root -p glocery_inventory_db < database/health-check.sql

SELECT 'users' AS table_name, COUNT(*) AS row_count FROM users
UNION ALL SELECT 'categories', COUNT(*) FROM categories
UNION ALL SELECT 'suppliers', COUNT(*) FROM suppliers
UNION ALL SELECT 'products', COUNT(*) FROM products
UNION ALL SELECT 'stock_batches', COUNT(*) FROM stock_batches
UNION ALL SELECT 'stock_movements', COUNT(*) FROM stock_movements
UNION ALL SELECT 'sales', COUNT(*) FROM sales
UNION ALL SELECT 'notifications', COUNT(*) FROM notifications
UNION ALL SELECT 'system_settings', COUNT(*) FROM system_settings;

-- Referential integrity: every check should return 0 issues
SELECT 'products without category' AS check_name, COUNT(*) AS issues
FROM products p LEFT JOIN categories c ON c.id = p.category_id
WHERE c.id IS NULL
UNION ALL
SELECT 'sales without product', COUNT(*)
FROM sales s LEFT JOIN products p ON p.id = s.product_id
WHERE p.id IS NULL
UNION ALL
SELECT 'stock_batches without product', COUNT(*)
FROM stock_batches b LEFT JOIN products p ON p.id = b.product_id
WHERE p.id IS NULL
UNION ALL
SELECT 'stock_batches without supplier', COUNT(*)
FROM stock_batches b LEFT JOIN suppliers s ON s.id = b.supplier_id
WHERE s.id IS NULL
UNION ALL
SELECT 'stock_movements without product', COUNT(*)
FROM stock_movements m LEFT JOIN products p ON p.id = m.product_id
WHERE p.id IS NULL
UNION ALL
SELECT 'stock_movements without batch', COUNT(*)
FROM stock_movements m LEFT JOIN stock_batches b ON b.id = m.batch_id
WHERE m.batch_id IS NOT NULL AND b.id IS NULL;

-- Consistency: product stock must equal the sum of remaining batch quantities.
-- Any row returned here is an inconsistency that needs investigation.
SELECT p.id, p.sku, p.stock_quantity,
       COALESCE(SUM(b.quantity_remaining), 0) AS batch_remaining
FROM products p
LEFT JOIN stock_batches b ON b.product_id = p.id
GROUP BY p.id, p.sku, p.stock_quantity
HAVING p.stock_quantity <> COALESCE(SUM(b.quantity_remaining), 0);

-- Settings must be a single singleton row.
SELECT 'settings rows (expected 1)' AS check_name, COUNT(*) AS value FROM system_settings;

-- Unread notifications snapshot.
SELECT 'unread notifications' AS check_name, COUNT(*) AS value FROM notifications WHERE is_read = 0;
