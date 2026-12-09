-- Split the Xiuxiu ordering entry while keeping the previous URL available.
SET NAMES utf8mb4;
START TRANSACTION;
SET @xiuxiu_parent = (SELECT menu_id FROM sys_menu WHERE parent_id=0 AND path='xiuxiu' ORDER BY menu_id LIMIT 1);
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by)
SELECT entry.title, @xiuxiu_parent, entry.sort_order, entry.path, 'xiuxiu/create', 1, 1, 'C', '0', '0', 'xiuxiu:customer', '#', 'admin'
FROM (
    SELECT '维修下单' AS title, 'create-repair' AS path, 1 AS sort_order
    UNION ALL SELECT '安装下单', 'create-install', 1
    UNION ALL SELECT '回收下单', 'create-recycle', 1
) entry
WHERE @xiuxiu_parent IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@xiuxiu_parent AND path=entry.path)
ORDER BY FIELD(entry.path, 'create-repair', 'create-install', 'create-recycle');

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r JOIN sys_menu m ON m.parent_id=@xiuxiu_parent
WHERE m.path IN ('create-repair', 'create-install', 'create-recycle')
  AND (r.role_key='xiuxiu_customer' OR EXISTS (
      SELECT 1 FROM sys_role_menu rm JOIN sys_menu legacy ON legacy.menu_id=rm.menu_id
      WHERE rm.role_id=r.role_id AND legacy.parent_id=@xiuxiu_parent AND legacy.path='create'
  ));

UPDATE sys_menu SET visible='1' WHERE parent_id=@xiuxiu_parent AND path='create';
COMMIT;
