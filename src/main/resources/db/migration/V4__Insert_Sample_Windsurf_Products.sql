-- Insert sample Tizaz products
INSERT INTO products (id, sku, name, description, category, price, cost_price, brand, model, size, color, weight, image_url, active, featured) VALUES
-- Boards
(gen_random_uuid(), 'BOARD-BEG-001', 'Beginner Tizaz Board', 'Perfect starter board with excellent stability and forgiveness', 'BOARDS', 899.99, 450.00, 'WindTech', 'Starter Pro', '320cm x 75cm', 'Blue', 12.5, 'https://example.com/images/board-beg-001.jpg', true, true),
(gen_random_uuid(), 'BOARD-INT-002', 'Intermediate Freeride Board', 'Versatile board for progressing Tizazers', 'BOARDS', 1299.99, 650.00, 'AeroWind', 'Freeride X', '285cm x 68cm', 'Red', 10.8, 'https://example.com/images/board-int-002.jpg', true, true),
(gen_random_uuid(), 'BOARD-ADV-003', 'Advanced Wave Board', 'High-performance board for wave sailing', 'BOARDS', 1899.99, 950.00, 'ProWave', 'Wave Master', '245cm x 58cm', 'Yellow', 8.2, 'https://example.com/images/board-adv-003.jpg', true, false),

-- Sails
(gen_random_uuid(), 'SAIL-BEG-004', 'Beginner Sail 5.5m²', 'Easy-to-handle sail for learning', 'SAILS', 449.99, 225.00, 'WindTech', 'Easy Rider', '5.5m²', 'White/Blue', 3.2, 'https://example.com/images/sail-beg-004.jpg', true, true),
(gen_random_uuid(), 'SAIL-INT-005', 'Freeride Sail 7.0m²', 'Versatile sail for various conditions', 'SAILS', 649.99, 325.00, 'AeroWind', 'Freeride Pro', '7.0m²', 'Red/Black', 4.1, 'https://example.com/images/sail-int-005.jpg', true, true),
(gen_random_uuid(), 'SAIL-ADV-006', 'Wave Sail 4.7m²', 'High-performance wave sailing', 'SAILS', 899.99, 450.00, 'ProWave', 'Wave Ripper', '4.7m²', 'Orange/Black', 2.8, 'https://example.com/images/sail-adv-006.jpg', true, false),

-- Masts
(gen_random_uuid(), 'MAST-ALU-007', 'Aluminum Mast 430cm', 'Durable aluminum mast for beginners', 'MASTS', 199.99, 100.00, 'WindTech', 'Alu Pro', '430cm', 'Silver', 2.1, 'https://example.com/images/mast-alu-007.jpg', true, false),
(gen_random_uuid(), 'MAST-CAR-008', 'Carbon Mast 460cm', 'Lightweight carbon fiber mast', 'MASTS', 599.99, 300.00, 'AeroWind', 'Carbon Elite', '460cm', 'Black', 1.4, 'https://example.com/images/mast-car-008.jpg', true, true),

-- Booms
(gen_random_uuid(), 'BOOM-ADJ-009', 'Adjustable Boom 160-220cm', 'Adjustable boom for various sail sizes', 'BOOMS', 299.99, 150.00, 'WindTech', 'Adjust Pro', '160-220cm', 'Black/Silver', 1.8, 'https://example.com/images/boom-adj-009.jpg', true, true),
(gen_random_uuid(), 'BOOM-FIX-010', 'Fixed Boom 180cm', 'Lightweight fixed boom', 'BOOMS', 249.99, 125.00, 'AeroWind', 'Fixed Elite', '180cm', 'Blue', 1.5, 'https://example.com/images/boom-fix-010.jpg', true, false),

-- Wetsuits
(gen_random_uuid(), 'WET-FULL-011', 'Full Wetsuit 3/2mm', 'Warm full wetsuit for cold conditions', 'WETSUITS', 199.99, 100.00, 'AquaGear', 'Thermal Pro', 'L', 'Black/Blue', 1.2, 'https://example.com/images/wet-full-011.jpg', true, true),
(gen_random_uuid(), 'WET-SHORT-012', 'Shorty Wetsuit 2mm', 'Flexible shorty for warm water', 'WETSUITS', 129.99, 65.00, 'AquaGear', 'Flex Shorty', 'M', 'Black/Red', 0.8, 'https://example.com/images/wet-short-012.jpg', true, true),

-- Accessories
(gen_random_uuid(), 'ACC-HARN-013', 'Tizaz Harness', 'Comfortable waist harness', 'ACCESSORIES', 89.99, 45.00, 'WindTech', 'Comfort Plus', 'L', 'Black', 0.6, 'https://example.com/images/acc-harn-013.jpg', true, false),
(gen_random_uuid(), 'ACC-FIN-014', 'Tizaz Fin Set', 'High-performance fin set', 'ACCESSORIES', 149.99, 75.00, 'ProWave', 'Speed Fins', 'Standard', 'Black', 0.3, 'https://example.com/images/acc-fin-014.jpg', true, true),
(gen_random_uuid(), 'ACC-BAG-015', 'Board Bag', 'Protective board transport bag', 'ACCESSORIES', 79.99, 40.00, 'WindTech', 'Protect Pro', '280cm', 'Grey', 1.1, 'https://example.com/images/acc-bag-015.jpg', true, false);

-- Insert inventory for the products
INSERT INTO inventory (product_id, warehouse_id, quantity, reserved_quantity, available_quantity, reorder_level, reorder_quantity, last_restocked_at)
SELECT 
    p.id,
    1, -- Main warehouse
    CASE 
        WHEN p.featured = true THEN 50
        ELSE 25
    END as quantity,
    0 as reserved_quantity,
    CASE 
        WHEN p.featured = true THEN 50
        ELSE 25
    END as available_quantity,
    10 as reorder_level,
    30 as reorder_quantity,
    CURRENT_TIMESTAMP as last_restocked_at
FROM products p
WHERE p.sku LIKE 'BOARD-%' OR p.sku LIKE 'SAIL-%' OR p.sku LIKE 'MAST-%' OR p.sku LIKE 'BOOM-%' OR p.sku LIKE 'WET-%' OR p.sku LIKE 'ACC-%';