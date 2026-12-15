# 云游广西小程序 · 功能扩充与图片补全 规格说明

> 状态：待评审（本文件批准后进入执行）
> 项目根：`c:\Users\mike jj\Desktop\wly毕设`
> 目标版本：v2.0（在现有 15 表 / 15 页基础上扩充）

---

## 1. 背景与目标

现有「云游广西」已具备景点浏览、筛选、收藏、打卡、足迹、评论、游记、线路规划等能力。
本次目标：

1. **借鉴携程 / 马蜂窝 / 高德等平台，新增 6 个功能模块**，提升产品完整度：
   - 门票预约 + 我的订单
   - 榜单中心（热门 / 收藏 / 打卡 / 口碑）
   - 每日签到与积分
   - 附近景点（按当前定位计算距离）
   - 景区公告（公告 / 活动 / 交通）
   - 搜索历史（本地 Storage）
2. **补全景区图片**：每个景点从 3 张扩展到 8 张（封面、远景、细节、入口、四季、晨昏、游客体验、航拍）。

---

## 2. 范围

### 2.1 包含

- 数据库结构扩充与种子数据补充（唯一入口 `tools/gen-init-sql.js`）
- 后端新增 4 组接口（门票、签到、公告、榜单）与 1 个扩展接口（附近景点）
- 小程序新增 7 个页面 + 4 个既有页面入口整合
- 两份说明书追加新功能章节

### 2.2 不包含

- 管理后台（Vue）新增页面；本次仅保证旧后台接口不受影响
- 真实微信支付、真实地图 SDK 配额、短信通知
- 真实微信 AppID/Secret 配置（继续保持 mock 登录）

---

## 3. 数据库变更

> 约束：**只能修改 `tools/gen-init-sql.js` 后重新生成 `sql/init.sql`**，禁止手改 `init.sql`。

### 3.1 `user` 表

新增字段：

```sql
`points` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '积分'
```

位置：`gender` 之后。

### 3.2 新增 3 张表

#### 16. `ticket_order` 门票订单

| 字段 | 类型 | 说明 |
|---|---|---|
| id | INT UNSIGNED AI | 主键 |
| user_id | INT UNSIGNED | 下单用户 |
| spot_id | INT UNSIGNED | 景点 |
| visit_date | DATE | 游玩日期 |
| quantity | INT | 数量 1-9 |
| total_price | DECIMAL(10,2) | 总价 |
| contact_name | VARCHAR(32) | 联系人 |
| contact_phone | VARCHAR(20) | 手机号 |
| status | TINYINT | 0待使用 1已使用 2已取消 |
| remark | VARCHAR(255) | 备注 |
| created_at | DATETIME | 下单时间 |

索引：`idx_order_user(user_id)`、`idx_order_spot(spot_id)`。

#### 17. `sign_in` 签到记录

| 字段 | 类型 | 说明 |
|---|---|---|
| id | INT UNSIGNED AI | 主键 |
| user_id | INT UNSIGNED | 用户 |
| sign_date | DATE | 签到日期 |
| points | INT | 本次获得积分 |
| created_at | DATETIME | 签到时间 |

唯一键：`uk_sign_user_date(user_id, sign_date)`。

#### 18. `notice` 景区公告

| 字段 | 类型 | 说明 |
|---|---|---|
| id | INT UNSIGNED AI | 主键 |
| title | VARCHAR(64) | 标题 |
| content | VARCHAR(1000) | 正文 |
| type | VARCHAR(16) | notice/activity/traffic |
| level | TINYINT | 1普通 2重要 |
| spot_id | INT UNSIGNED NULL | 关联景点 |
| city_id | INT UNSIGNED NULL | 关联地市 |
| status | TINYINT | 1发布 0下架 |
| publish_at | DATETIME | 发布时间 |

索引：`idx_notice_time(publish_at)`、`idx_notice_spot(spot_id)`。

### 3.3 图片扩充

`tools/gen-init-sql.js` 中 `SPOTS.forEach` 的 `gallery` 由 3 张改为 8 张，prompt 仍拼接景点名并统一走 `IMG()`：

1. 原封面 `s.img`
2. 远景全景
3. 细节特写
4. 景区入口 / 游客中心 / 标志性大门
5. 四季风光
6. 晨昏日出日落氛围
7. 游客体验 / 当地特色活动
8. 航拍俯瞰全貌

图片 id 规则不变：`spotId * 10 + k + 1`，`sort = k + 1`。
总量：39 景点 × 8 = **312 张**。

### 3.4 种子数据

- 门票订单 5 条（demo 用户 id=2）：2 条待使用（未来日期）、2 条已使用、1 条已取消；总价按景点门票 × 数量计算。
- 签到记录 5 条（demo，最近 1-5 天，今日留空以便体验签到）。
- 公告 8 条：覆盖 notice / activity / traffic 三种类型，含重点公告 2 条，关联漓江、德天、龙脊、涠洲岛、青秀山、通灵大峡谷、两江四湖等景点。
- demo 初始积分 120：由 `DataInitializer` 创建 demo 时写入（SQL 不直接写 user 行）。

### 3.5 生成与导入

```powershell
node tools/gen-init-sql.js
Get-Content sql\init.sql -Raw -Encoding UTF8 | & "C:\Program Files\MySQL\MySQL Server 5.7\bin\mysql.exe" --default-character-set=utf8mb4 -uroot -p
```

> 注意：`init.sql` 首行 `DROP DATABASE gx_tour`，导入会重建库；用户账号由后端启动时 `DataInitializer` 重建。

---

## 4. 后端设计

基础约定保持：`com.gx.tour`、端口 8080、统一响应 `{code,msg,data}`、需登录接口使用 `UserContext.requireUserId()`。

### 4.1 新增实体 / Mapper / VO

| 层 | 文件 | 说明 |
|---|---|---|
| entity | `TicketOrder.java` | 门票订单 |
| entity | `SignIn.java` | 签到记录 |
| entity | `Notice.java` | 公告 |
| mapper | `TicketOrderMapper.java` | 含 `selectByUser` 关联景点名称/封面 |
| mapper | `SignInMapper.java` | 基础 CRUD |
| mapper | `NoticeMapper.java` | 基础 CRUD |
| mapper | `RankMapper.java` | 4 条榜单 SQL |
| vo | `TicketOrderVO.java` | 订单 + 景点名称/封面/地址 + statusText |
| vo | `SigninVO.java` | signedToday/continuousDays/totalPoints/monthDays/days |
| vo | `NoticeVO.java` | 公告 + typeText + spotName/cityName |
| vo | `RankVO.java` | spotId/name/coverUrl/cityName/level/ticket/views/favoriteCount/checkinCount/rating/commentCount/value/rank |

### 4.2 修改既有文件

| 文件 | 修改 |
|---|---|
| `entity/User.java` | 新增 `private Integer points;` |
| `vo/SpotCardVO.java` | 新增 `private Double distance;`（附近景点用） |
| `config/DataInitializer.java` | `createIfAbsent` 增加初始积分参数；admin=0，demo=120 |
| `service/SpotService.java` | 新增 `nearby(lng, lat, radiusKm, limit)`：内存 Haversine 计算距离、过滤、排序、截断，复用 `SpotAssembler` |
| `controller/SpotController.java` | 新增 `GET /api/spots/nearby` |
| `dto/Requests.java` | 新增 `TicketOrderSave` 记录（spotId/visitDate/quantity/contactName/contactPhone/remark） |

### 4.3 新增接口清单

#### 门票订单（需登录）

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/tickets` | 下单：校验景点上架、数量 1-9、日期今天~+90 天、联系人/11 位手机号；`totalPrice = ticket × quantity`；status=0 |
| GET | `/api/tickets?status=` | 我的订单（status 可空），按下单时间倒序 |
| POST | `/api/tickets/{id}/cancel` | 取消：仅本人、仅 status=0 → 2 |
| POST | `/api/tickets/{id}/use` | 核销演示：仅本人、仅 status=0 → 1 |
| GET | `/api/tickets/{id}` | 订单详情 |

#### 签到积分（需登录）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/signins/status` | signedToday、continuousDays、totalPoints、monthDays、当月已签日期数组 |
| POST | `/api/signins` | 今日签到：基础 5 分；连续第 7 的倍数天额外 +5；写 `sign_in` 并累加 `user.points`；重复签到返回业务错误「今日已签到」 |

#### 公告（游客可读）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/notices?type=&cityId=&spotId=&page=&size=` | 分页，status=1 且 publish_at<=NOW()，level 降序 + 时间降序 |
| GET | `/api/notices/latest?limit=3` | 首页公告条 |
| GET | `/api/notices/{id}` | 公告详情 |

#### 榜单（游客可读）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/ranks?type=hot\|favorite\|checkin\|rating&limit=20` | 返回 `{type,label,unit,list}`；rank 由服务层编号 |

榜单口径：

- `hot`：`scenic_spot.views` 降序
- `favorite`：`scenic_spot.favorite_count` 降序
- `checkin`：`checkin` 按 spot 计数降序，其次 views
- `rating`：`comment`（status=1）平均分降序，其次评论数、views

#### 附近景点（游客可读）

`GET /api/spots/nearby?lng=108.32&lat=22.82&radius=100&limit=20`

- 球面距离（Haversine，km），只取 status=1 且有坐标景点
- 返回 `SpotCardVO`，额外携带 `distance`（保留 1 位小数）

### 4.4 登录拦截说明

`JwtInterceptor` 仅强制拦截 `/api/admin/**` 与 `/api/user/**`；新接口在 Controller/Service 内调用
`UserContext.requireUserId()` 完成登录校验，无需改拦截器。

---

## 5. 小程序设计

### 5.1 新增页面（7 个，各 4 文件）

| 页面 | 路由 | 功能要点 |
|---|---|---|
| 门票预约 | `pages/ticket/ticket?id=` | 景点信息、日期 picker（今天~+90 天）、数量步进器、联系人/手机号、实时总价、提交下单 |
| 我的订单 | `pages/order/order` | 顶部状态 tabs（全部/待使用/已使用/已取消）、订单卡片、取消 / 模拟核销 |
| 榜单中心 | `pages/rank/rank` | 4 个 tab；前三名奖牌样式；展示指标值与单位；点击进详情 |
| 签到有礼 | `pages/signin/signin` | 积分卡、签到按钮、连续天数、当月签到日历点阵、积分规则说明 |
| 景区公告 | `pages/notice/notice` | 类型筛选 tabs + 公告列表（重要标红、关联景点标签） |
| 公告详情 | `pages/notice-detail/notice-detail?id=` | 标题、类型/时间、正文、关联景点跳转 |
| 附近景点 | `pages/nearby/nearby` | `wx.getLocation` 授权 → 拉取 `/spots/nearby`；未授权时可手动选择城市中心坐标；卡片显示距离 |

新页面统一复用全局 `.card/.btn/.tag/.section-title/.loading` 与 `spot-card` / `empty` 组件。

### 5.2 既有页面整合

| 文件 | 修改 |
|---|---|
| `app.json` | 注册 7 个新页面 |
| `pages/index/index.js/wxml/wxss` | ①顶部公告条（最新 1 条，点击进公告详情）②快捷入口九宫格：榜单 / 附近 / 签到 / 公告 |
| `pages/spot/spot.js/wxml/wxss` | 底部操作栏改为「收藏 / 打卡 / 预约 / 导航」；`goTicket` 跳预约页；门票行显示「立即预约」 |
| `pages/mine/mine.js/wxml/wxss` | ①登录后刷新 `/auth/me` 并展示积分 ②新增菜单：我的订单、签到有礼、旅行榜单、景区公告、附近景点 |
| `pages/explore/explore.js/wxml/wxss` | 搜索历史：Storage key `gx_search_history`，最多 10 条；聚焦且无输入时展示 chips；支持单条删除与清空 |

### 5.3 交互细节

- 下单成功 → `wx.redirectTo` 我的订单。
- 取消订单 / 核销前使用 `wx.showModal` 二次确认。
- 签到成功用 `wx.showToast` 并刷新积分与日历。
- 附近景点定位失败：提示后展示「使用城市中心」兜底按钮（默认南宁 108.320004, 22.824020）。
- 所有新页面 `onShow` 重新拉取数据，保证登录态变化后数据同步。

---

## 6. 说明书更新

在项目根两份 docx 末尾追加章节（保留原内容）：

1. 《云游广西小程序使用说明书.docx》
   - 第 6 章 新增功能说明（门票预约、订单、榜单、签到积分、附近景点、公告、搜索历史）
2. 《云游广西小程序操作说明书.docx》
   - 操作步骤章节补充 7 个新页面的入口路径与操作流程、测试账号积分说明

实现方式：使用 `python-docx` 追加段落与表格；完成后读回校验章节存在、中文无乱码。

---

## 7. 验收标准

### 7.1 数据

- `spot_image` 计数 = 312，且每个 `spot_id` 恰为 8 张
- `notice` = 8、`ticket_order` = 5、`sign_in` = 5
- `user.points` 字段存在；demo 登录后 `/auth/me` 返回 points≥120

### 7.2 接口（后端已启动）

- 门票：下单 → 列表可见 → 取消 → 状态 2；核销 → 状态 1
- 签到：首次成功加分；再次签到返回「今日已签到」
- 公告：列表/最新/详情均返回 200 且中文正常
- 榜单：4 种 type 均返回非空 list 且 rank 连续
- 附近：传入南宁坐标，返回按 distance 升序的列表
- 既有接口（景点、收藏、打卡、评论、线路、笔记、管理后台）回归通过

### 7.3 小程序

- `node --check` 全部 JS 通过；全部 JSON `JSON.parse` 通过
- `app.json` 页面数与实际目录一致（22 页）
- 微信开发者工具编译无报错，7 个新页面可正常打开

### 7.4 说明书

- 两份 docx 可正常打开，新增章节存在且中文正常

---

## 8. 风险与回滚

| 风险 | 应对 |
|---|---|
| 重新导入数据库会清空现有数据 | 执行前提示；仅保留种子数据与账号，符合毕设演示场景 |
| 远程文生图 URL 首次加载慢 | 列表 `lazy-load`，详情图集按需渲染 |
| 榜单/公告种子数据少导致列表偏短 | 榜单在无数据时回落到浏览量口径；公告 8 条覆盖三类 |
| LocalDate 序列化格式异常 | 统一返回 `yyyy-MM-dd` 字符串；小程序按字符串展示 |

回滚方式：`git checkout -- tools/gen-init-sql.js sql/init.sql backend miniprogram` 并重新导入旧 `init.sql`。

---

## 9. 需要确认的决策

1. 是否接受**重建数据库**（会清空运行期产生的数据，仅保留种子数据）。
2. 图片统一使用远程文生图接口（不落地本地文件），是否接受首次加载较慢。
3. 说明书采用**追加章节**而非重写整本，是否接受。

批准本 spec 后开始执行，并按 `tasks.md` 顺序落地。
