SET NAMES utf8mb4;
START TRANSACTION;
INSERT IGNORE INTO xx_catalog_category(service_type,name,sort_order) VALUES ('repair','空调',1);
INSERT IGNORE INTO xx_catalog_product(category_id,name,service_item,keywords,sort_order)
SELECT c.id,p.name,p.service_item,p.keywords,p.sort_order
FROM xx_catalog_category c CROSS JOIN (
    SELECT '挂机空调维修' AS name, '家电维修' AS service_item, '壁挂 分体 不制冷 漏水' AS keywords, 1 AS sort_order
    UNION ALL SELECT '柜机空调维修' AS name, '家电维修' AS service_item, '立式 不制热 报错' AS keywords, 2 AS sort_order
    UNION ALL SELECT '中央空调维修' AS name, '家电维修' AS service_item, '风管机 多联机' AS keywords, 3 AS sort_order
) p WHERE c.service_type='repair' AND c.name='空调';

INSERT IGNORE INTO xx_catalog_category(service_type,name,sort_order) VALUES ('repair','冰箱',2);
INSERT IGNORE INTO xx_catalog_product(category_id,name,service_item,keywords,sort_order)
SELECT c.id,p.name,p.service_item,p.keywords,p.sort_order
FROM xx_catalog_category c CROSS JOIN (
    SELECT '冰箱维修' AS name, '家电维修' AS service_item, '冷藏 冷冻 结冰' AS keywords, 1 AS sort_order
    UNION ALL SELECT '冰柜维修' AS name, '家电维修' AS service_item, '冷柜 不制冷' AS keywords, 2 AS sort_order
) p WHERE c.service_type='repair' AND c.name='冰箱';

INSERT IGNORE INTO xx_catalog_category(service_type,name,sort_order) VALUES ('repair','洗衣机',3);
INSERT IGNORE INTO xx_catalog_product(category_id,name,service_item,keywords,sort_order)
SELECT c.id,p.name,p.service_item,p.keywords,p.sort_order
FROM xx_catalog_category c CROSS JOIN (
    SELECT '滚筒洗衣机维修' AS name, '家电维修' AS service_item, '不转 不脱水' AS keywords, 1 AS sort_order
    UNION ALL SELECT '波轮洗衣机维修' AS name, '家电维修' AS service_item, '排水 漏水' AS keywords, 2 AS sort_order
) p WHERE c.service_type='repair' AND c.name='洗衣机';

INSERT IGNORE INTO xx_catalog_category(service_type,name,sort_order) VALUES ('repair','热水器',4);
INSERT IGNORE INTO xx_catalog_product(category_id,name,service_item,keywords,sort_order)
SELECT c.id,p.name,p.service_item,p.keywords,p.sort_order
FROM xx_catalog_category c CROSS JOIN (
    SELECT '电热水器维修' AS name, '家电维修' AS service_item, '不加热 漏水' AS keywords, 1 AS sort_order
    UNION ALL SELECT '燃气热水器维修' AS name, '家电维修' AS service_item, '点火 不出热水' AS keywords, 2 AS sort_order
) p WHERE c.service_type='repair' AND c.name='热水器';

INSERT IGNORE INTO xx_catalog_category(service_type,name,sort_order) VALUES ('repair','水电与门窗',5);
INSERT IGNORE INTO xx_catalog_product(category_id,name,service_item,keywords,sort_order)
SELECT c.id,p.name,p.service_item,p.keywords,p.sort_order
FROM xx_catalog_category c CROSS JOIN (
    SELECT '水龙头维修' AS name, '水电维修' AS service_item, '龙头 滴水' AS keywords, 1 AS sort_order
    UNION ALL SELECT '开关插座维修' AS name, '水电维修' AS service_item, '电源 面板 跳闸' AS keywords, 2 AS sort_order
    UNION ALL SELECT '门锁维修' AS name, '门窗维修' AS service_item, '锁芯 门把手' AS keywords, 3 AS sort_order
    UNION ALL SELECT '窗户维修' AS name, '门窗维修' AS service_item, '滑轨 卡住' AS keywords, 4 AS sort_order
) p WHERE c.service_type='repair' AND c.name='水电与门窗';

INSERT IGNORE INTO xx_catalog_category(service_type,name,sort_order) VALUES ('repair','其他物品',6);
INSERT IGNORE INTO xx_catalog_product(category_id,name,service_item,keywords,sort_order)
SELECT c.id,p.name,p.service_item,p.keywords,p.sort_order
FROM xx_catalog_category c CROSS JOIN (
    SELECT '其他物品维修' AS name, '其他维修' AS service_item, '自定义 未列出' AS keywords, 1 AS sort_order
) p WHERE c.service_type='repair' AND c.name='其他物品';

INSERT IGNORE INTO xx_catalog_category(service_type,name,sort_order) VALUES ('install','空调',1);
INSERT IGNORE INTO xx_catalog_product(category_id,name,service_item,keywords,sort_order)
SELECT c.id,p.name,p.service_item,p.keywords,p.sort_order
FROM xx_catalog_category c CROSS JOIN (
    SELECT '挂机空调安装' AS name, '家电安装' AS service_item, '壁挂 分体' AS keywords, 1 AS sort_order
    UNION ALL SELECT '柜机空调安装' AS name, '家电安装' AS service_item, '立式' AS keywords, 2 AS sort_order
) p WHERE c.service_type='install' AND c.name='空调';

INSERT IGNORE INTO xx_catalog_category(service_type,name,sort_order) VALUES ('install','洗衣机',2);
INSERT IGNORE INTO xx_catalog_product(category_id,name,service_item,keywords,sort_order)
SELECT c.id,p.name,p.service_item,p.keywords,p.sort_order
FROM xx_catalog_category c CROSS JOIN (
    SELECT '滚筒洗衣机安装' AS name, '家电安装' AS service_item, '进水 排水' AS keywords, 1 AS sort_order
    UNION ALL SELECT '波轮洗衣机安装' AS name, '家电安装' AS service_item, '接水 水管' AS keywords, 2 AS sort_order
) p WHERE c.service_type='install' AND c.name='洗衣机';

INSERT IGNORE INTO xx_catalog_category(service_type,name,sort_order) VALUES ('install','电视与热水器',3);
INSERT IGNORE INTO xx_catalog_product(category_id,name,service_item,keywords,sort_order)
SELECT c.id,p.name,p.service_item,p.keywords,p.sort_order
FROM xx_catalog_category c CROSS JOIN (
    SELECT '电视挂架安装' AS name, '家电安装' AS service_item, '电视机 壁挂 支架' AS keywords, 1 AS sort_order
    UNION ALL SELECT '电热水器安装' AS name, '家电安装' AS service_item, '储水式' AS keywords, 2 AS sort_order
) p WHERE c.service_type='install' AND c.name='电视与热水器';

INSERT IGNORE INTO xx_catalog_category(service_type,name,sort_order) VALUES ('install','灯具',4);
INSERT IGNORE INTO xx_catalog_product(category_id,name,service_item,keywords,sort_order)
SELECT c.id,p.name,p.service_item,p.keywords,p.sort_order
FROM xx_catalog_category c CROSS JOIN (
    SELECT '吸顶灯安装' AS name, '灯具安装' AS service_item, '顶灯 照明' AS keywords, 1 AS sort_order
    UNION ALL SELECT '吊灯安装' AS name, '灯具安装' AS service_item, '餐厅灯 照明' AS keywords, 2 AS sort_order
) p WHERE c.service_type='install' AND c.name='灯具';

INSERT IGNORE INTO xx_catalog_category(service_type,name,sort_order) VALUES ('install','家具与挂件',5);
INSERT IGNORE INTO xx_catalog_product(category_id,name,service_item,keywords,sort_order)
SELECT c.id,p.name,p.service_item,p.keywords,p.sort_order
FROM xx_catalog_category c CROSS JOIN (
    SELECT '鞋柜组装' AS name, '家具与挂件安装' AS service_item, '玄关鞋柜' AS keywords, 1 AS sort_order
    UNION ALL SELECT '衣柜组装' AS name, '家具与挂件安装' AS service_item, '收纳柜' AS keywords, 2 AS sort_order
    UNION ALL SELECT '置物架安装' AS name, '家具与挂件安装' AS service_item, '搁板 挂架' AS keywords, 3 AS sort_order
) p WHERE c.service_type='install' AND c.name='家具与挂件';

INSERT IGNORE INTO xx_catalog_category(service_type,name,sort_order) VALUES ('install','其他物品',6);
INSERT IGNORE INTO xx_catalog_product(category_id,name,service_item,keywords,sort_order)
SELECT c.id,p.name,p.service_item,p.keywords,p.sort_order
FROM xx_catalog_category c CROSS JOIN (
    SELECT '其他物品安装' AS name, '其他安装' AS service_item, '自定义 未列出' AS keywords, 1 AS sort_order
) p WHERE c.service_type='install' AND c.name='其他物品';

INSERT IGNORE INTO xx_catalog_category(service_type,name,sort_order) VALUES ('recycle','空调',1);
INSERT IGNORE INTO xx_catalog_product(category_id,name,service_item,keywords,sort_order)
SELECT c.id,p.name,p.service_item,p.keywords,p.sort_order
FROM xx_catalog_category c CROSS JOIN (
    SELECT '旧挂机空调回收' AS name, '旧家电回收' AS service_item, '二手 壁挂 拆机' AS keywords, 1 AS sort_order
    UNION ALL SELECT '旧柜机空调回收' AS name, '旧家电回收' AS service_item, '立式 拆机' AS keywords, 2 AS sort_order
) p WHERE c.service_type='recycle' AND c.name='空调';

INSERT IGNORE INTO xx_catalog_category(service_type,name,sort_order) VALUES ('recycle','大家电',2);
INSERT IGNORE INTO xx_catalog_product(category_id,name,service_item,keywords,sort_order)
SELECT c.id,p.name,p.service_item,p.keywords,p.sort_order
FROM xx_catalog_category c CROSS JOIN (
    SELECT '旧冰箱回收' AS name, '旧家电回收' AS service_item, '冰柜 冷柜' AS keywords, 1 AS sort_order
    UNION ALL SELECT '旧洗衣机回收' AS name, '旧家电回收' AS service_item, '滚筒 波轮' AS keywords, 2 AS sort_order
    UNION ALL SELECT '旧电视回收' AS name, '旧家电回收' AS service_item, '电视机 显示器' AS keywords, 3 AS sort_order
) p WHERE c.service_type='recycle' AND c.name='大家电';

INSERT IGNORE INTO xx_catalog_category(service_type,name,sort_order) VALUES ('recycle','家具',3);
INSERT IGNORE INTO xx_catalog_product(category_id,name,service_item,keywords,sort_order)
SELECT c.id,p.name,p.service_item,p.keywords,p.sort_order
FROM xx_catalog_category c CROSS JOIN (
    SELECT '旧沙发回收' AS name, '旧家具回收' AS service_item, '布艺 皮沙发' AS keywords, 1 AS sort_order
    UNION ALL SELECT '旧衣柜回收' AS name, '旧家具回收' AS service_item, '柜子 收纳柜' AS keywords, 2 AS sort_order
) p WHERE c.service_type='recycle' AND c.name='家具';

INSERT IGNORE INTO xx_catalog_category(service_type,name,sort_order) VALUES ('recycle','数码电子',4);
INSERT IGNORE INTO xx_catalog_product(category_id,name,service_item,keywords,sort_order)
SELECT c.id,p.name,p.service_item,p.keywords,p.sort_order
FROM xx_catalog_category c CROSS JOIN (
    SELECT '旧手机回收' AS name, '废旧电子产品回收' AS service_item, '智能机 手机' AS keywords, 1 AS sort_order
    UNION ALL SELECT '旧电脑回收' AS name, '废旧电子产品回收' AS service_item, '笔记本 台式机 主机' AS keywords, 2 AS sort_order
) p WHERE c.service_type='recycle' AND c.name='数码电子';

INSERT IGNORE INTO xx_catalog_category(service_type,name,sort_order) VALUES ('recycle','其他物品',5);
INSERT IGNORE INTO xx_catalog_product(category_id,name,service_item,keywords,sort_order)
SELECT c.id,p.name,p.service_item,p.keywords,p.sort_order
FROM xx_catalog_category c CROSS JOIN (
    SELECT '其他物品回收' AS name, '其他回收' AS service_item, '自定义 未列出' AS keywords, 1 AS sort_order
) p WHERE c.service_type='recycle' AND c.name='其他物品';
COMMIT;
