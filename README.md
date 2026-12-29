# 光屿电影（GUANGYU CINEMA）—— 在线选座购票系统


本项目在标准影院购票业务之上完成了「光屿电影」品牌化与差异化改造：统一使用 `gy / guangyu` 标识（包名 `com.guangyu.cinema`、库名 `gy_cinema`、表前缀 `gy_`、接口前缀 `/api/gy/v1`），重新设计浅海蓝 + 暖光金视觉体系，演示影片采用 8 部院线热门影片并配高清海报（仅本地演示），并新增两个自有功能模块——**想看/看过片单与写评价**、**后台操作日志**；参考主流票务平台（猫眼）结构补充了**影院排片页、榜单页、我的中心（会员成长等级与统计）**，支持**多城市 / 多门店 / 地区与地址选择**（36 城 44 店，城市与门店全站记忆并联动场次），并补充**图形验证码 + 邮箱找回密码**、**城市管理**与**后台门店管理**。

- **前台**：首页轮播 / 分类入口 / 正在热映 / 即将开场 / 口碑榜 / 影片筛选排序 / 影片详情（想看·看过·评分与**追评**，按当前门店查场次）/ 影院页（**城市切换 + 行政区/商圈筛选 + 门店地址选择** + 影厅 + 7 天排片）/ 榜单页（票房榜·口碑榜·期待榜）/ 在线选座（**分区/情侣/VIP 差异化单价**）/ 模拟支付（15 分钟倒计时）/ 我的票夹（状态筛选、取消、退票、去评价、**出票/电子票二维码**，展示门店地址）/ **扫码查看电子票**（`/ticket`）/ 我的片单（想看 / 看过 Tab）/ 我的影评（删除）/ 我的中心（会员等级、累计消费、订单与片单统计）/ 个人设置（资料、头像上传、改密码）/ 登录注册（用户与管理员双入口）/ **找回密码（图形验证码 + 邮箱重置码）**
- **后台**：数据看板（4 统计卡片 + 近 7 日票房趋势 + 各影厅上座率 + 近 30 天影片票房排行）/ 电影管理（搜索、筛选、海报上传、逻辑删除）/ 分类管理 / **城市管理（新增/编辑/删除城市）** / **门店管理（地区概览、城市筛选、门店 CRUD、启停、自动初始化影厅）** / 影厅管理（自动生成座位模板）/ 座位可视化配置（普通、情侣、VIP、不可用）/ 排片管理（时间冲突检测、自动散场时间、取消）/ 订单管理 / **用户管理（编辑账号/昵称/手机号/邮箱/角色/密码、启用/禁用）** / **评价管理（编辑/隐藏/删除评价、配置每人每片追评上限）** / **价格策略（前中后排系数、情侣/VIP 系数、分区占比）** / **出票核验（扫码/票号核验、票据记录）** / **操作日志** / 个人中心

## 项目说明

光屿电影是一个影院在线选座购票系统，覆盖影片浏览、影院与场次、可视化选座、下单支付、电子票与闸机核验、评价追评，以及后台的排片、订单、用户、价格与日志运营等完整业务链路。

| 模块 | 内容 |
| --- | --- |
| 平台与公共层 | 统一响应与异常、JWT 与权限拦截器、审计切面、定时任务、数据库与演示数据 |
| 前台业务 | 影片浏览、影院与榜单、选座下单、支付退票、电子票、评价追评、片单、我的中心 |
| 后台运营 | 数据看板、影片/分类/城市/门店/影厅/座位/排片/订单/用户/评价/价格/核验/日志 |
| 工程与质量 | 接口文档、7 套自动化测试、部署脚本与使用说明 |

## 技术栈

| 端 | 技术 | 版本 |
| --- | --- | --- |
| 后端 | Java / Spring Boot / MyBatis-Plus / MySQL / jjwt / Hutool / Knife4j / Spring AOP / Lombok | 21 / 3.2.3 / 3.5.5 / 8.0+ / 0.12.3 / 5.8.26 / 4.4.0 |
| 构建 | Maven | 3.9.9 |
| 前端 | Vue 3（Composition API）/ Element Plus / Vue Router / Pinia / Axios / ECharts / Vite | 3.4.21 / 2.6.3 / 4.3.0 / 2.1.7 / 1.15.2 / 5.5.0 / 5.2.0 |
| 数据库 | MySQL | 8.0（本机端口 3306） |
| 电子票二维码 | ZXing（Java 生成二维码 PNG） | 3.5.3 |
| 城市 / 多门店 | `gy_city` 城市表 + `gy_venue` 门店表（城市/行政区/商圈/地址）+ `gy_hall.venue_id`；Pinia `gy_region` 本地记忆 + 全站联动 | 不新增依赖 |

## 工程标识

| 项 | 值 |
| --- | --- |
| 中文品牌 / 英文标识 | 光屿电影 / GUANGYU CINEMA |
| 后端基础包 | `com.guangyu.cinema`（保留 controller / service / mapper / entity / dto / vo 原分层与类名） |
| Maven 坐标与产物 | `com.guangyu` : `gy-cinema-server` → `springboot/target/gy-cinema-server.jar` |
| 前端包名 | `gy-cinema-web` |
| 数据库 / 表前缀 | `gy_cinema` / `gy_`（共 18 张表：原 11 张 + `gy_city`、`gy_venue`、`gy_watchlist`、`gy_audit_log`、`gy_ticket`、`gy_price_config`、`gy_comment_config`） |
| 后端接口 | 统一前缀 `/api/gy/v1`（前端仍请求 `/api`，由 Vite / Nginx 转发到 `/api/gy/v1`；`/uploads`、`/doc.html`、`/v3/api-docs` 不加前缀） |
| 浏览器存储键 | `gy_member`（登录态）、`gy_region`（当前城市/门店） |
| 端口 | 后端 8080、前端 5173（`strictPort: true`） |

## 视觉设计（晨光海盐 / Morning Tide）

- **配色**：浅海蓝 `#66b3dd`（主色）、晨光金 `#f2bd6a`（评分/强调）、柔雾珊瑚 `#f3a8a8`（热映/提醒）、墨蓝 `#243d50`（文字）；页面底色为浅蓝→珍珠白→暖白的晨光渐变，配柔和光斑，不使用深色状态栏或黑色侧栏。
- **质感**：大圆角（20~28px）珍珠白玻璃卡片、细浅蓝描边、柔蓝投影；前台导航为磨砂玻璃胶囊式高亮，后台侧栏为冰蓝→暖白渐变 + 白色胶囊选中态。
- **重点页面**：首页晨光海面 Hero（浅蓝渐变 + 海报微旋转卡片 + 胶囊搜索）；登录/注册左右分栏（晨光渐变 + 日晕与白岛插画 + 白色表单卡）；详情页浅色玻璃头图与独立区块卡；座位图为浅海蓝座位、暖金 VIP、柔粉情侣；看板为浅蓝/暖金/薄荷/珊瑚粉彩图表。
- **品牌资产**：自制浅海蓝 + 晨光太阳 + 白岛水波 Logo 与 favicon；8 张热门影片高清海报（600px 宽 JPG，统一圆角白框与柔光投影）与 6 个光屿配色头像。
- **移动端**：双行导航（品牌行 + 横向滚动菜单行）、Hero 不遮挡搜索、看板卡片竖排、图表标签稀疏显示、登录注册折叠为单列。

## 目录结构

```text
cinema-ticket-system/
├── db/                                # 数据库脚本
│   ├── init.sql                       # 建库 gy_cinema + 18 张表 + 管理员 + 10 个分类
│   ├── demo.sql                       # 演示数据（可反复执行）：6 用户 / 8 部热门影片 / 36 城 44 门店 / 58 影厅 / 718 排片 / 106 订单 / 13 评论 / 2 条想看
│   ├── generate-demo.mjs              # 演示数据生成器（Node，重新生成 demo.sql）
│   └── setup-db.bat / reset-demo.bat  # 一键初始化 / 仅重置演示数据（GBK + CRLF）
├── springboot/                        # 后端 Spring Boot 3.2
│   ├── pom.xml
│   └── src/main/java/com/guangyu/cinema/
│       ├── common/                    # Result、PageResult、BaseEntity、LogicDeleteEntity、UserContext、注解、枚举、异常
│       ├── config/                    # Cors、Jackson、MyBatis-Plus、WebMvc（/api/gy/v1 前缀 + 拦截器 + 静态资源）
│       ├── security/                  # JwtUtils、JwtAuthInterceptor、AdminAuthInterceptor
│       ├── controller/portal/         # 前台 10 个：Movie、Order、Payment、Auth、User、Comment、GyWatchlist、GyBoard、GyCinema、Ticket
│       ├── controller/admin/          # 后台 13 个：Movie、Category、City、Venue、Hall、Schedule、Order、User、Comment、Dashboard、GyAuditLog、Ticket、Pricing
│       ├── service/                   # 业务服务 + GyWatchlistService、GyAuditLogService、GyBoardService、GyCinemaService、CityService、CaptchaService、PasswordResetService、VenueManageService、TicketService、PricingService、CommentConfigService
│       ├── mapper/ entity/ dto/ vo/   # MyBatis-Plus 数据访问与模型
│       ├── aspect/GyAuditAspect.java  # 操作日志切面（@GyAudit，仅记录成功的管理端写操作）
│       ├── task/OrderTask.java        # 每分钟处理超时订单、散场自动完成与排片结束
│       ├── utils/OrderNoGenerator.java
│       └── MainApplication.java
│   └── src/main/resources/
│       ├── mapper/                    # MovieMapper.xml、OrderMapper.xml、ScheduleMapper.xml
│       └── application.yml
├── vue/                               # 前端 Vue 3 + Vite
│   ├── public/gy-logo.svg             # 光屿 Logo（同时作为 favicon 源）
│   ├── public/favicon.svg             # 站点图标
│   └── src/
│       ├── api/                       # request.js + portal(11 文件) + admin(14 文件)
│       ├── components/common/         # MovieCard.vue、ProfilePanel.vue、CityPickerDialog.vue（城市/地区选择）
│       ├── layouts/                   # PortalLayout.vue、AdminLayout.vue
│       ├── router/index.js            # 路由（含 /boards、/cinemas、/my、/my/watchlist、/admin/audit-logs）
│       ├── stores/useUserStore.js     # Pinia 登录态（键：gy_member）
│       ├── stores/useRegionStore.js   # 城市/门店共享状态（键：gy_region，本地记忆 + 全站联动）
│       ├── styles/global.css          # 光屿主题：浅海蓝 #66b3dd + 暖光金 #f2bd6a
│       ├── utils/                     # fileUrl.js、format.js
│       └── views/portal|admin/        # 前台 17 页（含找回密码/榜单/影院/我的中心）、后台 15 页（含城市/门店管理）
├── uploads/demo/                      # 8 张 600px 高清 JPG 海报（poster-1~8.jpg）+ 6 个光屿配色头像
├── tools/                             # 自动化验收脚本
│   ├── test-flows.mjs                 # 接口全流程（98 项）
│   ├── flow-ui.mjs                    # 无头 Edge 真实点击流程（38 项）
│   ├── deep-tests.mjs                 # 深度边界（57 项）
│   ├── gy-feature-test.mjs            # 光屿自有模块：想看片单 + 操作日志（41 项）
│   ├── maoyan-test.mjs                # 新增用户能力：看过/写评价、榜单、地区门店、影院、我的中心（99 项）
│   ├── verify-new.mjs                 # 找回密码、城市/门店管理、用户编辑（21 项）
│   └── feature-v2-test.mjs            # 电子票/二维码核验、价格策略、追评与评价管理（42 项）
├── scripts/                           # run-api.bat / run-web.bat
├── docs/开发文档.md                   # 完整开发文档（含光屿改造、部署、数据库、接口、测试）
└── start.bat / stop.bat / stop-port.bat
```

## 快速启动

### 方式一：一键脚本（推荐）

1. 确认 MySQL80 服务已启动；若首次运行或需要重建数据，双击 `db\setup-db.bat`（导入 `init.sql` + `demo.sql`，数据库名 `gy_cinema`）。
2. 双击项目根目录 **`start.bat`**：清理 8080 / 5173 旧占用 → 打开后端与前端窗口 → `curl` 轮询就绪后自动打开浏览器。
3. 访问：

   - 前台：<http://localhost:5173>

   - 后台：<http://localhost:5173/admin>（或登录页切到「管理员登录」）

   - 接口文档：<http://localhost:8080/doc.html>（OpenAPI JSON：`/v3/api-docs`）

4. 停止：双击 `stop.bat`。

> 所有 `.bat` 均为 **GBK + CRLF**；修改时请保持 ANSI/GBK 编码。`start.bat` 提示找不到 jar 时请先执行 `cd springboot` 打包生成 `target\gy-cinema-server.jar`。

### 方式二：手动命令

```bash
# 1) 初始化数据库（首次）——按提示输入 MySQL root 密码
mysql -uroot -p --default-character-set=utf8mb4 < db/init.sql
mysql -uroot -p --default-character-set=utf8mb4 < db/demo.sql

# 2) 启动后端（未打包时先 cd springboot && mvn clean package -DskipTests）
#    数据库密码用环境变量传入，避免写死在配置里：set MYSQL_PASSWORD=你的密码
cd springboot
java -Dfile.encoding=UTF-8 -jar target/gy-cinema-server.jar

# 3) 启动前端
cd vue
npm run dev
```

### 演示账号

| 角色 | 账号 | 密码 | 说明 |
| --- | --- | --- | --- |
| 普通用户 | `user1` ~ `user5` | `123456` | user1 昵称「影迷小王」，含 4 条已发布评价、1 条待评价已完成订单、1 笔待支付、1 笔已支付、1 笔已退票、2 部想看影片 |
| 管理员 | `admin` | `admin123` | 登录页需切换到「管理员登录」Tab |

> 登录页的「用户登录 / 管理员登录」是互斥入口：普通账号从管理员入口登录、管理员从用户入口登录都会被拒绝。

## 演示数据（关键统计）

- 用户 6（1 管理员 + user1~user5）、分类 10、门店 44（覆盖 36 城；郑州·光屿中心店为默认大本营，核心 7 店每店 3 厅，其余城市门店 1 厅）、影厅 58（IMAX / 4DX / 普通厅）
- 院线热门影片 8 部（7 部正在上映 + 1 部即将上映《流浪地球3》）：《哪吒之魔童闹海》8.4、《欢迎来龙餐馆》8.7、《八仙！》8.2、《流浪地球3》待映（暂无评分）、《南京照相馆》8.7、《镖人：风起大漠》7.4、《功夫女足》5.9、《想你了》6.8；海报为 600px 宽高清 JPG（`uploads/demo/poster-1.jpg` ~ `poster-8.jpg`，合计约 0.9MB）
- 排片 718 场（核心店保留历史/今天/未来完整排片，其余门店未来 7 天每天 2~4 场；含「已取消」演示）；场次座位 2,736+ 行
- 订单 106 笔：**今日 9 笔 = 8 笔已支付合计 ¥805.00 + 1 笔待支付**；其余为已完成 50、已退票 10、未来场次已支付 10、已取消 27；支付流水 78 条；评论 13 条
- 片单演示 2 条（user1 想看《欢迎来龙餐馆》《流浪地球3》，`mark_type=1`）；操作日志初始为空，后台执行写操作后自动生成
- `demo.sql` 中所有时间均以 `CURDATE()/NOW()` 为基准生成，任意一天导入都有「今天/未来」的排片、今日订单与近 7 日趋势，可反复执行

> **海报版权说明**：`uploads/demo/poster-1.jpg` ~ `poster-8.jpg` 为公开渠道获取的院线影片宣传海报，统一压缩至 600px 宽（JPG），仅用于本地学习与功能演示，版权归各片方/发行方所有；请勿用于商业用途，正式上线请替换为已授权素材。

## 核心实现要点

1. **选座防超卖（三层并发控制）**：`SELECT ... FOR UPDATE` 行级悲观锁 → `UPDATE gy_schedule_seat SET status=?, version=version+1 WHERE id=? AND status=?` 原子双检 → `version` 版本号自增。
2. **15 分钟未支付自动取消**：`OrderTask` 每分钟执行，取消超时待支付订单并释放座位；已支付且散场的订单自动变为已完成；已散场排片置为已结束。
3. **退票**：仅已支付且距开场 ≥ 30 分钟的订单可退，释放座位、订单置为已退票、支付流水同步退款。
4. **排片冲突检测**：散场时间 = 开场时间 + 片长 + 15 分钟清场；同一影厅时间重叠即拒绝并提示冲突影片与时段。
5. **评价**：购票观影（订单已完成/散场）或标记「看过」后即可评价；详情页「观众评价」区始终展示写评价入口（未满足时点「标记看过并评价」一键完成）；每人每部影片限评一次，评分 1~10 分，逻辑删除后可重新评价；评价带「购票观影 / 看过」来源标签；后台接口支持隐藏/显示。
6. **鉴权**：`JwtAuthInterceptor`（Token + 查库校验状态，禁用账号旧 Token 立即 403）+ `AdminAuthInterceptor`（`/api/gy/v1/admin/**` 需 ADMIN，`@RequireRole`）；密码使用 Hutool BCrypt。
7. **想看 / 看过片单**：登录用户可在详情页标记/取消「想看」或「看过」，两者互斥切换；`gy_watchlist` 通过 `mark_type` 区分（1 想看 / 2 看过），`/my/watchlist?type=2` 查看看过片单；想看人数、看过人数分别统计；不影响订单与排片。
8. **榜单**：`/boards` 提供票房榜（已支付/已完成订单累计金额）、口碑榜（在映影片评分）、期待榜（想看人数）三个榜单，匿名可访问，实时统计。
9. **地区与地址选择**：顶部导航或影院页点击城市切换，弹层含 36 城热门入口、拼音首字母分组与搜索；影院页按行政区、商圈筛选门店，点选地址卡片即切换当前门店；当前城市 + 门店存于 `gy_region` 全站记忆，影片详情场次、选座页、订单与支付均显示并联动门店。
10. **影院排片**：`/cinemas` 展示当前门店 3 个影厅信息与 7 天排片表，支持按日期与影片筛选，场次直接进入选座；已开场场次置灰不可购票。
11. **我的中心**：`/my` 展示会员成长等级（普通/银卡/金卡/黑金影迷，按累计消费 0/200/500/1000 升级）、升级进度、订单与片单/影评统计及快捷服务入口；`/profile` 保留资料与密码修改。
12. **操作日志**：后台写操作（影片/分类/门店/影厅/座位/排片/用户/评价管理）标注 `@GyAudit`，切面记录操作人、模块、动作、对象、摘要与 IP；不记录密码/Token；日志写入失败不影响业务；后台 `/admin/audit-logs` 支持模块、关键词、日期筛选。
13. **接口前缀**：`WebMvcConfig.configurePathMatch` 仅对本项目 Controller 加 `/api/gy/v1`，`/uploads`、文档与静态资源路径不变；Vite 代理 `/api` → `/api/gy/v1`。
14. **找回密码**：`/auth/captcha` 生成算术图形验证码（3 次错误失效），`/auth/forgot/send` 校验用户名/邮箱/验证码后生成 6 位重置码，`/auth/forgot/reset` 限制 5 次尝试并重置密码；默认 `dev-return-code=false`，本地演示可在后端控制台日志查看重置码，生产请接入邮件通道。
15. **城市与门店**：后台可新增/编辑/删除城市；门店必须选择城市管理中已存在的城市，城市名称/首字母自动带出。门店停用后，前台门店列表、影片场次、影厅、选座、下单与支付都会拒绝；停用门店不能新增影厅。
16. **并发与幂等**：订单取消/退票/支付/定时任务均使用带状态条件的原子更新，避免“支付成功又被超时任务取消”等竞态；取消排片时若订单状态已变为已支付则整笔回滚；新建排片对影厅行加锁，避免并发产生重叠排片；片单唯一键与评论串行化避免并发重复写入。
17. **电子票**：已支付/已完成订单可「出票」，生成唯一票号与二维码（二维码内容为带令牌的 `/ticket?token=...` 链接，可公开查看票据）；后台「出票核验」扫码或输入票号核验，重复核验会被拒绝；已核验票据不可退票，退票自动作废未核验票据。
18. **差异化定价**：座位单价 = 排片票价 × 分区系数（前/中/后排）× 座位类型系数（情侣/VIP），座位图按座位返回单价，订单总价按座位单价合计；后台「价格策略」可随时调整系数与前后排占比，关闭后统一按排片票价。
19. **追评**：同一用户同一影片默认最多评价 3 条（后台可配置 1-10 条），达到上限后提示删除或改配置；管理员账号可直接在影片详情写评价用于测试，无需购票或标记看过。

## 测试与验收

| 测试 | 结果 |
| --- | --- |
| 后端 `mvn package`（JDK 21） | BUILD SUCCESS → `target/gy-cinema-server.jar` |
| 前端 `npm run build` | 成功（`vue/dist`） |
| `tools/test-flows.mjs`（接口全流程） | 98 / 98 通过 |
| `tools/flow-ui.mjs`（无头浏览器真实点击） | 38 / 38 通过 |
| `tools/deep-tests.mjs`（深度边界） | 57 / 57 通过 |
| `tools/gy-feature-test.mjs`（想看片单 + 操作日志） | 41 / 41 通过 |
| `tools/maoyan-test.mjs`（看过/写评价 + 榜单 + 地区门店 + 影院 + 我的中心） | 99 / 99 通过 |
| `tools/verify-new.mjs`（找回密码 + 城市/门店管理 + 用户编辑） | 21 / 21 通过 |
| `tools/feature-v2-test.mjs`（电子票/二维码核验 + 价格策略 + 追评与评价管理） | 42 / 42 通过 |
| **合计** | **396 / 396 通过** |

运行前请先导入 `db/demo.sql`（测试会改动业务数据，结束后再次导入即可恢复）；接口测试与深度测试直接访问 `http://localhost:8080/api/gy/v1`，浏览器测试访问 `http://localhost:5173`。详细步骤见 `docs/开发文档.md` 第 5 章。

## 环境要求

| 工具 | 版本 | 说明 |
| --- | --- | --- |
| JDK | 21（Temurin 21 及以上） | 运行/编译后端，`JAVA_HOME` 指向 JDK 21 |
| Maven | 3.8+ | 打包后端 |
| MySQL | 8.0+ | 库 `gy_cinema`，字符集 utf8mb4；root 密码自行设置，通过 `MYSQL_PASSWORD` 传给后端 |
| Node.js / npm | 18+ | 前端开发与构建 |

## 常见问题

| 问题 | 解决 |
| --- | --- |
| 8080 / 5173 被占用 | 双击 `stop.bat`，或 `start.bat` 启动前自动清理；注意 8080 上其他项目也会被一并关闭 |
| 后端启动报 `Unknown database 'gy_cinema'` | 尚未初始化数据库：双击 `db\setup-db.bat` |
| 接口 404 | 确认访问的是 `/api/gy/v1/...`；前端请通过 `<http://localhost:5173>` 访问以走 Vite 代理；生产 Nginx 需把 `/api/(.*)` 重写为 `/api/gy/v1/$1` |
| 双击 `start.bat` 乱码/闪退 | 批处理被保存成了 UTF-8 或 LF；请保持 GBK + CRLF |
| 海报/头像不显示 | 确认后端 8080 已启动且工作目录为 `springboot`（`/uploads/**` 由后端静态映射） |
| 想恢复初始演示状态 | 双击 `db\reset-demo.bat`（完整重建表与分类则运行 `db\setup-db.bat`） |
| 新增城市后门店里选不到 | 先到后台「城市管理」新增城市，再到「门店管理」新增门店；城市下有门店时城市不能删除 |
| 找回密码收不到重置码 | 本地演示未接邮件服务，重置码会打印在后端控制台；生产请接入 `NotificationSender` 并保持 `dev-return-code=false` |
| 修改代码后打包失败 | 旧 jar 正在运行被占用：先停止后端再执行 `mvn package` |

更多说明见 `docs/开发文档.md`。