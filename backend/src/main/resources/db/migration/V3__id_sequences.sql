-- ID sequences for the rows the app itself inserts (Receive delivery, quick-create product).
-- The seeder writes explicit IDs and moves these sequences past them afterwards.

CREATE SEQUENCE product_id_seq;
CREATE SEQUENCE supplier_delivery_id_seq;
CREATE SEQUENCE supplier_delivery_line_id_seq;
CREATE SEQUENCE stock_movement_id_seq;

SELECT setval('product_id_seq', (SELECT coalesce(max(id), 0) + 1 FROM product), false);
SELECT setval('supplier_delivery_id_seq', (SELECT coalesce(max(id), 0) + 1 FROM supplier_delivery), false);
SELECT setval('supplier_delivery_line_id_seq', (SELECT coalesce(max(id), 0) + 1 FROM supplier_delivery_line), false);
SELECT setval('stock_movement_id_seq', (SELECT coalesce(max(id), 0) + 1 FROM stock_movement), false);
