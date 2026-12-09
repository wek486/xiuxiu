-- Adds the optional historical service item column to existing Xiuxiu installations.
SET @xx_service_item_sql = (
    SELECT IF(COUNT(*) = 0,
        'ALTER TABLE xx_order ADD COLUMN service_item VARCHAR(80) NULL AFTER service_type',
        'SELECT 1')
    FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'xx_order' AND column_name = 'service_item'
);
PREPARE xx_service_item_stmt FROM @xx_service_item_sql;
EXECUTE xx_service_item_stmt;
DEALLOCATE PREPARE xx_service_item_stmt;
