# 修修 · Xiuxiu

基于若依的上门维修、安装、回收服务管理平台。客户下单后，系统按**服务区域 + 岗位**匹配工作人员，支持接单、上门、服务处理和客户验收。

## 功能

| 使用人 | 可以做什么 |
| --- | --- |
| 客户 | 从维修、安装、回收入口下单，按分类或关键词选设备，定位当前位置并补充门牌号，跟踪进度，联系负责人，确认或退回结果 |
| 工作人员 | 查看匹配的待接订单，接单或放弃，报告开始赶往，打开高德上门导航，记录服务结果和照片 |
| 管理员 | 管理服务区域、工作人员和手机号，配置区域与岗位组合，查看订单、指派和改派 |

客户详情的主流程是 **待接单 → 已接单 → 赶往中 → 服务中 → 待确认 → 已完成**。师傅点击「开始赶往」后会更新客户页面。已打开的客户订单详情支持每 15 秒刷新和手动刷新。

## 项目结构

- `backend/` 为 Spring Boot、MyBatis、MySQL 和 Redis 后端。修修业务代码位于 `ruoyi-admin/src/main/java/com/ruoyi/xiuxiu/`。
- `frontend/` 为 Vue 3、Vite 和 Element Plus 前端。修修页面位于 `src/views/xiuxiu/`。

## 在本地运行

需要 JDK 25（本地验证环境，源码目标 Java 17）、Maven 3.9、Node.js 24、MySQL 8 和 Redis。下方使用 Windows PowerShell，数据库与 Redis 默认连接本机。

### 1. 初始化 MySQL

新建空数据库 `ry-vue`，字符集设为 `utf8mb4`。在数据库客户端选择 `ry-vue` 后，按顺序执行 `backend/sql/` 下的脚本。

1. `ry_20260417.sql`
2. `quartz.sql`
3. `xiuxiu.sql`
4. `xiuxiu_service_items.sql`
5. `xiuxiu_order_menus.sql`
6. `xiuxiu_catalog.sql`
7. `xiuxiu_catalog_demo.sql`（可选，添加 17 个分类、36 个目录项目）

若已有若依库，只运行适用于该库的 `xiuxiu*.sql` 脚本。若依基础 SQL 用于初始化空库，包含删除和重建基础表的语句。

### 2. 启动后端

启动 Redis，在运行 `com.ruoyi.RuoYiApplication` 的环境中设置以下变量。可以直接配置在 IDEA 的运行配置中。数据库账号按实际安装填写，配置不要提交到 Git。

| 环境变量 | 用途 |
| --- | --- |
| `XIUXIU_DB_URL` | 可选，默认连接 `127.0.0.1:3306/ry-vue` |
| `XIUXIU_DB_USERNAME` | MySQL 用户名 |
| `XIUXIU_DB_PASSWORD` | MySQL 密码 |
| `XIUXIU_JWT_SECRET` | 用 64 字节随机数据生成的 Base64 字符串 |
| `XIUXIU_UPLOAD_DIR` | 可选，默认 `./uploadPath` |
| `XIUXIU_REDIS_HOST`、`XIUXIU_REDIS_PORT`、`XIUXIU_REDIS_PASSWORD` | 可选，默认连接 `localhost:6379` |
| `XIUXIU_AMAP_WEB_KEY` | 可选，高德开放平台的「Web 服务」Key，启用下单地址定位 |
| `XIUXIU_AMAP_PROXY` | 可选，后端访问高德需要代理时使用，例如 `http://127.0.0.1:7897` |

Windows PowerShell 中可生成 JWT 密钥并在同一终端构建和启动。

```powershell
$env:XIUXIU_JWT_SECRET = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(64))
Set-Location backend
mvn -pl ruoyi-admin -am -DskipTests package
java -jar ruoyi-admin/target/ruoyi-admin.jar
```

后端默认端口为 `8080`。

### 3. 启动前端

```powershell
Set-Location frontend
npm ci
npm run dev -- --port 5173
```

打开 [http://localhost:5173](http://localhost:5173)。Vite 会将开发接口请求代理到本地后端的 `8080` 端口。生产构建命令是 `npm run build:prod`。

### 4. 创建第一笔订单

1. 用新初始化库的若依管理员账号 `admin` 登录，本地默认密码为 `admin123`。初次登录后修改密码。
2. 在「修修服务 → 服务区域管理」新增并启用一个区域。
3. 在「工作人员管理」新增工作人员，配置区域和岗位。另在「系统管理 → 用户管理」创建客户账号，分配「修修客户」角色。
4. 用客户账号下单，再用匹配的工作人员账号接单、开始赶往并提交结果，最后回到客户账号确认。

使用浏览器定位时，页面须通过 `localhost` 或 HTTPS 访问，并允许位置权限。高德 Key 只有后端使用。未接入定位时仍可手动填写地址，工作人员可以打开高德按地址查询。

## 来源和许可证

本项目基于 [RuoYi-Vue](https://gitee.com/y_project/RuoYi-Vue) 和 [RuoYi-Vue3](https://gitcode.com/yangzongzhuan/RuoYi-Vue3)。上游 MIT 许可证分别保留在 [后端](backend/LICENSE) 和 [前端](frontend/LICENSE)。
