# 云游广西 v2.0 任务清单

> 依赖顺序执行；每完成一项勾选并在 TodoWrite 中同步状态。
> 未经批准不执行；数据库导入前先确认可重建。

## A. 数据层

- [x] **T1 扩充图片**：修改 `tools/gen-init-sql.js` 中 `SPOTS.forEach` 的 `gallery`，由 3 张改为 8 张（封面/远景/细节/入口/四季/晨昏/游客体验/航拍），prompt 内含景点名。
  - 验证：生成后 `spot_image` 记录数 = 312。
- [x] **T2 新增表结构**：在 `gen-init-sql.js` 建表区追加 `ticket_order`（16）、`sign_in`（17）、`notice`（18）；`user` 表新增 `points`。
- [x] **T3 新增种子数据**：门票订单 5 条、签到 5 条（最近 1-5 天）、公告 8 条；更新末尾 `console.log` 统计输出。
- [x] **T4 重新生成并导入**：`node tools/gen-init-sql.js` → PowerShell 管道导入 MySQL。
  - 验证 SQL：`spot_image=312`、每 spot=8、`notice=8`、`ticket_order=5`、`sign_in=5`、中文正常。

## B. 后端

- [x] **T5 实体与 Mapper**：新增 `entity/TicketOrder.java`、`SignIn.java`、`Notice.java`；新增 `mapper/TicketOrderMapper.java`（含 `selectByUser` join 景点）、`SignInMapper.java`、`NoticeMapper.java`、`RankMapper.java`（4 条榜单 SQL）。
- [x] **T6 VO 与模型调整**：新增 `vo/TicketOrderVO.java`、`SigninVO.java`、`NoticeVO.java`、`RankVO.java`；`User.java` 加 `points`；`SpotCardVO.java` 加 `distance`。
- [x] **T7 门票模块**：`dto/Requests.java` 加 `TicketOrderSave`；新增 `service/TicketService.java`、`controller/TicketController.java`（下单/列表/详情/取消/核销）；日期与 11 位手机号校验。
- [x] **T8 签到积分**：新增 `service/SigninService.java`、`controller/SigninController.java`；签到 5 分、连续 7 的倍数 +5；累加 `user.points`。
- [x] **T9 公告模块**：新增 `service/NoticeService.java`、`controller/NoticeController.java`（分页/最新/详情），组装 typeText、spotName、cityName。
- [x] **T10 榜单模块**：新增 `service/RankService.java`、`controller/RankController.java`；hot/favorite/checkin/rating 四种口径，返回 `{type,label,unit,list}`。
- [x] **T11 附近景点**：`SpotService.nearby(...)` 使用 Haversine 计算并排序；`SpotController` 增加 `GET /api/spots/nearby`；结果填充 `distance`。
- [x] **T12 初始积分**：`DataInitializer` 支持初始积分参数（admin=0，demo=120）。
- [x] **T13 编译**：`mvn -q -DskipTests compile` 通过；启动后端无异常。

## C. 小程序

- [x] **T14 注册页面**：`miniprogram/app.json` 追加 `ticket / order / rank / signin / notice / notice-detail / nearby` 共 7 页。
- [x] **T15 门票页**：新增 `pages/ticket/*`（4 文件）：日期 picker、数量步进、联系人/手机号、总价实时计算、提交跳订单页。
- [x] **T16 订单页**：新增 `pages/order/*`：状态 tabs、订单卡片、取消/模拟核销（二次确认）。
- [x] **T17 榜单页**：新增 `pages/rank/*`：4 tab、前三名奖牌、指标值与单位、点击进详情。
- [x] **T18 签到页**：新增 `pages/signin/*`：积分卡、签到按钮、连续天数、当月点阵、规则说明。
- [x] **T19 公告页**：新增 `pages/notice/*` 与 `pages/notice-detail/*`：类型筛选、重要标识、正文与关联景点跳转。
- [x] **T20 附近页**：新增 `pages/nearby/*`：定位授权、距离列表、授权失败用南宁中心兜底。
- [x] **T21 首页整合**：`index.js/wxml/wxss` 增加公告条与快捷入口（榜单/附近/签到/公告）。
- [x] **T22 景点页整合**：`spot.js/wxml/wxss` 底部操作栏改为收藏/打卡/预约/导航，门票行加「立即预约」。
- [x] **T23 我的页整合**：`mine.js/wxml/wxss` 展示积分并刷新 `/auth/me`，新增 5 个菜单入口。
- [x] **T24 搜索历史**：`explore.js/wxml/wxss` 实现 `gx_search_history`（最多 10 条、单删、清空、聚焦展示）。
- [x] **T25 语法校验**：全部 JS `node --check`、全部 JSON `JSON.parse` 通过；页面数与目录一致。

## D. 文档与交付

- [x] **T26 使用说明书**：在《云游广西小程序使用说明书.docx》末尾追加新增功能章节。
- [x] **T27 操作说明书**：在《云游广西小程序操作说明书.docx》末尾追加 7 个新页面操作流程与积分说明。
  - 验证：python-docx 读回，标题存在、中文正常。
- [x] **T28 联调回归**：后端启动后逐一验证 6 个新模块 + 既有收藏/打卡/评论/线路/笔记接口；输出结果清单。
- [x] **T29 汇总汇报**：向用户列出新增功能入口、测试账号（admin/demo，密码 123456）、demo 初始积分与重启说明。

## E. 关键约束

- 数据库只改 `tools/gen-init-sql.js` 再生成 `sql/init.sql`。
- 所有接口保持 `{code,msg,data}`；新需登录接口在服务层调用 `UserContext.requireUserId()`。
- 新页面复用 `.card/.btn/.tag/.section-title/.loading` 与 `spot-card` / `empty` 组件。
- 不修改管理后台；不引入新的后端依赖。
