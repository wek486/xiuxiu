SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS xx_catalog_category (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    service_type VARCHAR(24) NOT NULL,
    name VARCHAR(80) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    UNIQUE KEY xx_catalog_category_name (service_type, name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS xx_catalog_product (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    category_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    service_item VARCHAR(80) NOT NULL,
    keywords VARCHAR(255) NOT NULL DEFAULT '',
    sort_order INT NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    UNIQUE KEY xx_catalog_product_name (category_id, name),
    FOREIGN KEY (category_id) REFERENCES xx_catalog_category(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

SET @xx_catalog_column = (
    SELECT IF(COUNT(*) = 0,
        'ALTER TABLE xx_order ADD COLUMN catalog_product_id BIGINT NULL, ADD CONSTRAINT xx_order_catalog_fk FOREIGN KEY (catalog_product_id) REFERENCES xx_catalog_product(id)',
        'SELECT 1')
    FROM information_schema.columns
    WHERE table_schema=DATABASE() AND table_name='xx_order' AND column_name='catalog_product_id'
);
PREPARE xx_catalog_stmt FROM @xx_catalog_column;
EXECUTE xx_catalog_stmt;
DEALLOCATE PREPARE xx_catalog_stmt;
