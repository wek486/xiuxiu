SET @xx_coords_sql = (
    SELECT IF(COUNT(*) = 0,
        'ALTER TABLE xx_order ADD COLUMN address_longitude DECIMAL(9,6) NULL, ADD COLUMN address_latitude DECIMAL(8,6) NULL',
        'SELECT 1')
    FROM information_schema.columns
    WHERE table_schema=DATABASE() AND table_name='xx_order' AND column_name='address_longitude'
);
PREPARE xx_coords_stmt FROM @xx_coords_sql;
EXECUTE xx_coords_stmt;
DEALLOCATE PREPARE xx_coords_stmt;
