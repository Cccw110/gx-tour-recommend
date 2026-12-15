/**
 * 生成 sql/init.sql（建库建表 + 广西风景导览系统种子数据）
 * 运行：node tools/gen-init-sql.js
 *
 * 说明：
 *  - 仅生成结构与业务种子数据；管理员/演示账号由后端 DataInitializer 用 BCrypt 创建。
 *  - 景点/线路/笔记图片使用后端静态目录 /spots 下的本地图片，避免文生图首次请求返回“生成中”占位图。
 */
const fs = require('fs');
const path = require('path');

const OUT = path.join(__dirname, '..', 'sql', 'init.sql');

const IMG = (prompt, size = 'landscape_4_3') =>
  `https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=${encodeURIComponent(prompt)}&image_size=${size}`;

const esc = (v) => (v === null || v === undefined ? 'NULL' : `'${String(v).replace(/'/g, "''").replace(/\\/g, '\\\\')}'`);
const num = (v) => (v === null || v === undefined ? 'NULL' : Number(v));

// 由"最佳季节"文案推导归一化季节标签，供筛选使用
const SEASON_ORDER = ['春', '夏', '秋', '冬'];
const monthSeason = (m) => (m >= 3 && m <= 5 ? '春' : m >= 6 && m <= 8 ? '夏' : m >= 9 && m <= 11 ? '秋' : '冬');
function deriveSeasons(text) {
  if (!text || text.includes('四季')) return '春,夏,秋,冬';
  const set = new Set();
  const rest = String(text).replace(/(\d+)\s*-\s*(?:次年)?(\d+)\s*月/g, (_, a, b) => {
    let from = +a;
    let to = +b;
    if (to < from) to += 12; // 跨年，如 10-次年4月
    for (let x = from; x <= to; x++) set.add(monthSeason(((x - 1) % 12) + 1));
    return ' ';
  });
  rest.replace(/(\d+)\s*月/g, (_, a) => {
    set.add(monthSeason(+a));
    return ' ';
  });
  if (!set.size) return '春,夏,秋,冬';
  return SEASON_ORDER.filter((s) => set.has(s)).join(',');
}

// ---------------------------------------------------------------- 地市
const CITIES = [
  { key: 'nanning', name: '南宁市', code: '450100', lng: 108.320004, lat: 22.82402, intro: '广西首府，绿城南宁，半城绿树半城楼' },
  { key: 'liuzhou', name: '柳州市', code: '450200', lng: 109.411703, lat: 24.314617, intro: '工业名城与山水园林交融，螺蛳粉之乡' },
  { key: 'guilin', name: '桂林市', code: '450300', lng: 110.299121, lat: 25.274215, intro: '桂林山水甲天下，喀斯特峰林与漓江画廊' },
  { key: 'wuzhou', name: '梧州市', code: '450400', lng: 111.297604, lat: 23.474803, intro: '百年商埠骑楼城，岭南风情水上门户' },
  { key: 'beihai', name: '北海市', code: '450500', lng: 109.119254, lat: 21.473343, intro: '南珠故郡，银滩与涠洲岛的滨海度假地' },
  { key: 'fangchenggang', name: '防城港市', code: '450600', lng: 108.345478, lat: 21.614631, intro: '西南门户边陲明珠，海在城中城在海中' },
  { key: 'qinzhou', name: '钦州市', code: '450700', lng: 108.624175, lat: 21.967127, intro: '中华白海豚之乡，三娘湾畔渔歌晚' },
  { key: 'guigang', name: '贵港市', code: '450800', lng: 109.602146, lat: 23.0936, intro: '荷城贵港，西山佛荔与浔郁平原' },
  { key: 'yulin', name: '玉林市', code: '450900', lng: 110.154393, lat: 22.63136, intro: '岭南都会，云天宫与大容山云海' },
  { key: 'baise', name: '百色市', code: '451000', lng: 106.616285, lat: 23.897742, intro: '红城百色，峡谷天坑与红色记忆' },
  { key: 'hezhou', name: '贺州市', code: '451100', lng: 111.552056, lat: 24.414141, intro: '姑婆山下黄姚古镇，千年石桥梦回明清' },
  { key: 'hechi', name: '河池市', code: '451200', lng: 108.062105, lat: 24.695899, intro: '世界长寿之乡，红水河穿城而过' },
  { key: 'laibin', name: '来宾市', code: '451300', lng: 109.229772, lat: 23.733766, intro: '圣堂山云海杜鹃，忻城土司文化之乡' },
  { key: 'chongzuo', name: '崇左市', code: '451400', lng: 107.353926, lat: 22.404108, intro: '中越边关山水画廊，德天瀑布跨国飞泻' },
];

// ---------------------------------------------------------------- 主题标签
const TAGS = [
  { name: '山水风光', icon: 'mountain' },
  { name: '滨海海岛', icon: 'island' },
  { name: '古镇古村', icon: 'oldtown' },
  { name: '瀑布峡谷', icon: 'waterfall' },
  { name: '民族民俗', icon: 'ethnic' },
  { name: '红色旅游', icon: 'red' },
  { name: '溶洞奇观', icon: 'cave' },
  { name: '梯田田园', icon: 'terrace' },
  { name: '温泉康养', icon: 'hotspring' },
  { name: '边关风情', icon: 'border' },
];

// ---------------------------------------------------------------- 本地图片
// 图片放在 backend/src/main/resources/static/spots，由后端静态目录直接提供，稳定可加载
const LOCAL_IMG = (file) => `http://localhost:8080/spots/${file}`;
const LOCAL_COVER_IDS = new Set([1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 30, 31, 32, 33, 34, 35, 36, 37, 38, 39]);
const THEME_BY_TAG = {
  山水风光: 'karst',
  滨海海岛: 'beach',
  古镇古村: 'ancient',
  瀑布峡谷: 'waterfall',
  民族民俗: 'folk',
  红色旅游: 'city',
  溶洞奇观: 'cave',
  梯田田园: 'terrace',
  温泉康养: 'city',
  边关风情: 'forest',
};
const THEME_KEYS = ['karst', 'beach', 'ancient', 'waterfall', 'terrace', 'forest', 'folk', 'city', 'cave'];
const THEMES = THEME_KEYS.map((k) => LOCAL_IMG(`theme-${k}.jpg`));
const themeOfSpot = (spot) => `theme-${THEME_BY_TAG[TAGS[spot.t[0]].name] || 'karst'}.jpg`;

// ---------------------------------------------------------------- 景点
// t: 标签索引（对应 TAGS 下标）
const SPOTS = [
  { name: '漓江风景名胜区', c: 'guilin', lvl: '5A', ticket: 215, season: '4-10月', open: '08:30-17:00', traffic: '桂林市区乘9路/双层巴士至竹江码头，或磨盘山码头乘船游览', addr: '桂林市灵川县磨盘山码头', lng: 110.2901, lat: 25.2148, t: [0], intro: '漓江发源于华南第一峰猫儿山，从桂林到阳朔约83公里水程，两岸峰林倒映清流，是喀斯特地貌最经典的山水画廊，有“百里漓江，百里画廊”之誉。', img: '广西桂林漓江清晨山水风光，喀斯特峰林倒映江面，竹筏渔翁撒网，薄雾缭绕，专业风光摄影，超高清' },
  { name: '象山景区', c: 'guilin', lvl: '5A', ticket: 55, season: '四季皆宜', open: '06:30-21:30', traffic: '桂林市区乘2路、57路、58路至象山公园站', addr: '桂林市象山区滨江路1号', lng: 110.2972, lat: 25.2611, t: [0], intro: '因山形酷似巨象伸鼻畅饮漓江水而得名，是桂林城徽原型。象鼻与象身之间的水月洞通透如月，江月相映，为桂林山水标志性景观。', img: '广西桂林象鼻山，夕阳下的城徽地标，漓江水面倒影，橙紫色晚霞，风光摄影' },
  { name: '龙脊梯田', c: 'guilin', lvl: '4A', ticket: 80, season: '5-6月灌水期 / 9-10月金秋', open: '全天开放', traffic: '桂林汽车站乘班车至龙胜，转景区专线车约2小时', addr: '桂林市龙胜各族自治县龙脊镇', lng: 110.1184, lat: 25.7746, t: [7, 4], intro: '始建于元代的壮族瑶族梯田群，从山脚盘绕至山顶，层层叠叠形如天梯。五月灌水如镜、金秋稻浪翻涌，被誉为“世界梯田之冠”。', img: '广西龙胜龙脊梯田灌水期，层层水田映照天空，云雾缭绕山间，壮寨木楼点缀，航拍视角' },
  { name: '阳朔西街', c: 'guilin', lvl: '4A', ticket: 0, season: '四季皆宜', open: '全天开放', traffic: '桂林汽车南站乘班车至阳朔约1.5小时，西街位于县城中心', addr: '桂林市阳朔县阳朔镇西街', lng: 110.4966, lat: 24.7788, t: [2], intro: '始建于隋代的千年古街，青石板路两侧店铺林立，中西文化在此交融，酒吧、手作与小吃云集，是阳朔夜生活与慢时光的代名词。', img: '广西阳朔西街夜景，青石板古街，暖黄灯笼与招牌灯光，游人如织，文艺氛围' },
  { name: '两江四湖·日月双塔', c: 'guilin', lvl: '4A', ticket: 60, season: '四季皆宜', open: '08:30-22:00', traffic: '桂林市区乘1路、2路、10路至日月双塔站', addr: '桂林市秀峰区榕湖北路', lng: 110.2937, lat: 25.2686, t: [0], intro: '由漓江、桃花江与木龙湖、桂湖、榕湖、杉湖构成的城市水系，乘船夜游可见日月双塔金光璀璨，山环水绕的城景一览无余。', img: '桂林两江四湖日月双塔夜景，金色铜塔与银塔倒映湖面，城市灯光璀璨，夜色迷人' },
  { name: '银子岩', c: 'guilin', lvl: '4A', ticket: 65, season: '四季皆宜', open: '08:00-17:30', traffic: '阳朔县城乘专线车约40分钟', addr: '桂林市荔浦市马岭镇', lng: 110.4523, lat: 24.8886, t: [6], intro: '典型的层楼式溶洞，贯穿十二座山峰，洞内钟乳石晶莹剔透、洁白如银，音乐石屏与雪山飞瀑等景观被誉为“世界溶洞奇观”。', img: '广西银子岩溶洞内部，洁白钟乳石与石笋，五彩灯光映照，奇幻地下世界' },

  { name: '青秀山风景区', c: 'nanning', lvl: '5A', ticket: 20, season: '四季皆宜', open: '06:00-23:00', traffic: '南宁地铁3号线青秀山站，或乘公交6路、10路', addr: '南宁市青秀区青山路19号', lng: 108.3831, lat: 22.7976, t: [0, 4], intro: '南宁的城市绿肺，邕江畔的亚热带植物王国。苏铁园、龙象塔与观音禅寺错落山间，登塔可俯瞰邕城全景，春季桃花、夏季荷花接力绽放。', img: '南宁青秀山龙象塔与热带园林，绿意葱茏，邕江环绕城市天际线，晴日航拍' },
  { name: '广西民族博物馆', c: 'nanning', lvl: '4A', ticket: 0, season: '四季皆宜', open: '09:00-17:00（周一闭馆）', traffic: '南宁地铁1号线民族大学站转公交，或乘601路', addr: '南宁市青秀区青环路11号', lng: 108.3921, lat: 22.7719, t: [4], intro: '以广西十二个世居民族为主题，铜鼓造型的主楼极具辨识度。馆藏铜鼓数量居世界前列，系统展示壮、瑶、苗、侗等民族的服饰、节庆与建筑。', img: '广西民族博物馆铜鼓造型建筑外观，蓝天白云，现代民族风格建筑摄影' },
  { name: '三街两巷历史文化街区', c: 'nanning', lvl: '4A', ticket: 0, season: '四季皆宜', open: '全天开放', traffic: '南宁地铁1号线朝阳广场站步行约10分钟', addr: '南宁市兴宁区兴宁路', lng: 108.3206, lat: 22.8175, t: [2], intro: '南宁规模最大的历史文化街区，保留兴宁路、民生路等百年骑楼与金狮巷民居群，青砖灰瓦间汇聚老字号小吃与文创店铺。', img: '南宁三街两巷骑楼老街夜景，岭南骑楼建筑，暖色灯光，市井烟火气' },
  { name: '南宁方特东盟神画', c: 'nanning', lvl: '4A', ticket: 280, season: '四季皆宜', open: '10:00-18:00', traffic: '南宁地铁3号线心圩站转景区接驳车', addr: '南宁市良庆区玉洞大道10号', lng: 108.2712, lat: 22.7302, t: [4], intro: '以东盟十国文化为主题的大型高科技主题乐园，通过4D影院、悬挂式飞行影院等项目沉浸式演绎东南亚风情，适合家庭亲子出行。', img: '大型主题乐园夜景，东南亚风格建筑与城堡，烟花绽放，绚丽灯光，游乐园氛围' },

  { name: '柳侯公园', c: 'liuzhou', lvl: '4A', ticket: 0, season: '四季皆宜', open: '06:00-22:00', traffic: '柳州市区乘4路、19路至柳侯公园站', addr: '柳州市城中区文惠路60号', lng: 109.411, lat: 24.3165, t: [2], intro: '为纪念唐代文学家柳宗元而建，园内柳侯祠、罗池、柑香亭古意盎然，是柳州千年文脉所在，也是市民晨练听曲的日常去处。', img: '柳州柳侯公园古典园林，祠堂飞檐与池塘垂柳，晨雾中的中式园林摄影' },
  { name: '龙潭公园', c: 'liuzhou', lvl: '4A', ticket: 0, season: '四季皆宜', open: '06:30-22:00', traffic: '柳州市区乘3路、21路至龙潭公园站', addr: '柳州市鱼峰区龙潭路43号', lng: 109.4034, lat: 24.2847, t: [0, 4], intro: '喀斯特峰林环抱碧潭，山下侗族风雨桥与鼓楼相映成趣，被誉为“山青、水秀、洞奇、石美、林茂”的城市山水大观园。', img: '柳州龙潭公园喀斯特山峰与碧绿潭水，侗族风雨桥，民族风情，风光摄影' },
  { name: '卡乐星球欢乐世界', c: 'liuzhou', lvl: '4A', ticket: 199, season: '四季皆宜', open: '10:00-18:00', traffic: '柳州市区乘快5号线至卡乐星球站', addr: '柳州市柳东新区新柳大道115号', lng: 109.5091, lat: 24.3462, t: [4], intro: '以科幻与壮乡神话为主题的乐园，太阳部落、卡乐小镇等区域融合过山车等大型游乐设备与沉浸式演艺，是柳州年轻人的热门打卡地。', img: '现代主题乐园全景，彩色游乐设施与过山车，蓝天白云，欢乐热闹氛围' },

  { name: '涠洲岛', c: 'beihai', lvl: '5A', ticket: 115, season: '4-11月', open: '全天开放（船班08:00-17:00）', traffic: '北海国际客运港乘船约70分钟', addr: '北海市海城区涠洲镇', lng: 109.1189, lat: 21.0426, t: [1, 6], intro: '中国最年轻的火山岛，火山口地质公园、五彩滩与滴水丹屏记录着万年前的喷发痕迹，环岛骑行可见教堂、渔村与湛蓝海水的热带风情。', img: '广西北海涠洲岛火山海岸，玄武岩礁石与湛蓝海水，五彩滩日落，航拍海岛风光' },
  { name: '北海银滩', c: 'beihai', lvl: '4A', ticket: 0, season: '5-10月', open: '全天开放', traffic: '北海市区乘3路、17路至银滩站', addr: '北海市银海区银滩大道', lng: 109.1552, lat: 21.4118, t: [1], intro: '以“滩长平、沙细白、水温净、浪柔软”著称，24公里银白沙滩在阳光下泛着柔光，被誉为“天下第一滩”，是观日出与戏浪的胜地。', img: '广西北海银滩，洁白细沙与碧蓝海水，椰树成排，阳光明媚，海滨度假风光' },
  { name: '北海老街', c: 'beihai', lvl: '4A', ticket: 0, season: '四季皆宜', open: '全天开放', traffic: '北海市区乘2路、3路至中山路站', addr: '北海市海城区珠海路', lng: 109.1128, lat: 21.4846, t: [2], intro: '始建于1883年的骑楼老街，中西合璧的券廊式建筑绵延1.4公里，斑驳墙面与南洋花窗见证着北海开埠通商的历史。', img: '广西北海老街骑楼建筑，斑驳斑墙与南洋风格花窗，复古街景，人文摄影' },

  { name: '德天跨国瀑布', c: 'chongzuo', lvl: '5A', ticket: 80, season: '6-10月丰水期', open: '08:00-17:30', traffic: '南宁乘班车至大新县，转景区专线约3小时', addr: '崇左市大新县硕龙镇德天村', lng: 106.7553, lat: 22.8555, t: [3, 9], intro: '横跨中越两国的亚洲第一跨国瀑布，归春河水从70米高的断崖三叠倾泻，雨季水势磅礴，与相邻的越南板约瀑布共同构成边关奇观。', img: '中越边境德天跨国瀑布，丰水期三叠飞瀑倾泻，碧绿河水与青山，气势磅礴，航拍' },
  { name: '明仕田园', c: 'chongzuo', lvl: '4A', ticket: 55, season: '四季皆宜', open: '08:00-18:00', traffic: '大新县城乘专线车约40分钟', addr: '崇左市大新县堪圩乡明仕村', lng: 107.0369, lat: 22.8334, t: [7, 0], intro: '被称作“小桂林”的喀斯特田园，明仕河蜿蜒穿过稻田与凤尾竹，乘竹筏顺流而下，山影入水宛如徐徐展开的水墨长卷。', img: '广西明仕田园喀斯特山水，竹筏漂流在明仕河上，稻田与凤尾竹，水墨画般风光' },
  { name: '友谊关', c: 'chongzuo', lvl: '4A', ticket: 20, season: '四季皆宜', open: '08:00-17:00', traffic: '凭祥市区乘公交至友谊关景区约30分钟', addr: '崇左市凭祥市友谊镇', lng: 106.6856, lat: 22.0622, t: [9, 5], intro: '中国九大名关之一，自汉代设关至今已有两千余年，关楼雄踞两山之间，是祖国南大门的历史见证，也是中越边贸往来的重要通道。', img: '广西凭祥友谊关关楼，雄伟城楼与青山，边关要塞，清晨光线，建筑摄影' },

  { name: '通灵大峡谷', c: 'baise', lvl: '4A', ticket: 115, season: '4-10月', open: '08:00-17:30', traffic: '靖西市区乘专线车约1小时', addr: '百色市靖西市湖润镇新灵村', lng: 106.6913, lat: 23.0918, t: [3], intro: '峡谷内原始森林遮天蔽日，通灵大瀑布单级落差188米，为亚洲单级落差最高的瀑布之一，谷底暗河、溶洞与古崖葬遗迹交织神秘。', img: '广西通灵大峡谷瀑布，高落差飞瀑倾泻入峡谷，原始森林藤蔓环绕，雾气弥漫' },
  { name: '大石围天坑群', c: 'baise', lvl: '4A', ticket: 90, season: '4-10月', open: '08:30-17:00', traffic: '百色乘班车至乐业县，转景区专线约2小时', addr: '百色市乐业县同乐镇', lng: 106.5557, lat: 24.7821, t: [6], intro: '乐业天坑群是世界上数量最集中的天坑群，大石围天坑垂直深度613米，坑底原始森林密布，被誉为“世界天坑之都”。', img: '广西乐业大石围天坑俯瞰，巨大圆形天然坑洞，坑壁植被与云雾，震撼航拍视角' },
  { name: '百色起义纪念园', c: 'baise', lvl: '5A', ticket: 0, season: '四季皆宜', open: '09:00-17:00（周一闭馆）', traffic: '百色市区乘1路、5路至纪念馆站', addr: '百色市右江区城东大道', lng: 106.6286, lat: 23.9086, t: [5], intro: '为纪念1929年百色起义而建，由百色起义纪念馆、粤东会馆、碑林等组成，邓小平同志曾在此领导革命，是全国红色旅游经典景区。', img: '百色起义纪念馆建筑外观，庄重现代纪念馆与纪念广场，蓝天，红色旅游摄影' },

  { name: '巴马长寿村', c: 'hechi', lvl: '4A', ticket: 0, season: '四季皆宜', open: '全天开放', traffic: '南宁乘班车至巴马县约4小时', addr: '河池市巴马瑶族自治县甲篆乡平安村', lng: 107.2068, lat: 24.2171, t: [9], intro: '世界长寿之乡的核心村落，盘阳河碧水穿村而过，百岁老人比例居世界前列，游客多来此探访长寿秘诀、品尝火麻汤与山泉水。', img: '广西巴马拉长寿村，盘阳河清澈碧水穿过山村，青山倒影，瑶族村寨，田园风光' },
  { name: '三门海', c: 'hechi', lvl: '4A', ticket: 90, season: '四季皆宜', open: '08:00-17:30', traffic: '凤山县城乘专线车约40分钟', addr: '河池市凤山县袍里乡坡心村', lng: 107.0432, lat: 24.5437, t: [6], intro: '世界罕见的水上天坑与溶洞结合体，七个天窗串珠般排列，乘船穿行洞中可见天光倾泻水面，被誉为“世界之窗”。', img: '广西凤山三门海水上天坑，乘船穿行溶洞天窗，天光洒落碧绿水面，奇幻景观' },
  { name: '刘三姐故里景区', c: 'hechi', lvl: '4A', ticket: 60, season: '四季皆宜', open: '08:30-17:30', traffic: '宜州区乘1路公交至流河寨', addr: '河池市宜州区庆远镇流河寨', lng: 108.6534, lat: 24.4917, t: [4], intro: '壮族歌仙刘三姐的故乡，下枧河两岸翠竹成荫，对歌台、流河寨还原壮族歌圩盛景，可听山歌、看壮锦、体验浓浓壮乡风情。', img: '广西宜州下枧河壮族村寨，翠竹与歌仙桥，壮族姑娘对歌，民族风情摄影' },

  { name: '黄姚古镇', c: 'hezhou', lvl: '4A', ticket: 100, season: '四季皆宜', open: '全天开放', traffic: '贺州市区乘班车至昭平县黄姚镇约2小时', addr: '贺州市昭平县黄姚镇', lng: 111.2093, lat: 24.2608, t: [2], intro: '发祥于宋代的千年古镇，九宫八卦式的街巷布局与三百余座明清宅院保存完好，带龙桥、石板街与古榕树构成“梦境家园”般的画卷。', img: '广西黄姚古镇清晨，带龙桥与青石板街，古榕树与青砖老宅，薄雾中水墨意境' },
  { name: '姑婆山国家森林公园', c: 'hezhou', lvl: '4A', ticket: 75, season: '4-10月', open: '08:00-17:30', traffic: '贺州市区乘25路公交至姑婆山景区', addr: '贺州市八步区姑婆山大道', lng: 111.4507, lat: 24.6015, t: [0], intro: '林木覆盖率超九成的原始森林，仙姑瀑布、方家茶园与九铺香酒坊点缀山间，是《茶是故乡浓》等影视剧的取景地，空气清新宜人。', img: '广西姑婆山原始森林瀑布，飞瀑落入清潭，古木参天，光影斑驳，清新自然风光' },

  { name: '梧州骑楼城', c: 'wuzhou', lvl: '4A', ticket: 0, season: '四季皆宜', open: '全天开放', traffic: '梧州市区乘3路、12路至骑楼城站', addr: '梧州市万秀区大中路', lng: 111.3095, lat: 23.4763, t: [2], intro: '现存规模最大的骑楼建筑群之一，560余幢骑楼绵延数公里，南洋风貌与岭南特色交融，龟苓膏、纸包鸡等老字号遍布街巷。', img: '广西梧州骑楼城街景，连绵成片的南洋风骑楼立面，黄昏暖光，人文纪实摄影' },
  { name: '龙母庙', c: 'wuzhou', lvl: '4A', ticket: 30, season: '四季皆宜', open: '08:00-17:30', traffic: '梧州市区乘1路、3路至龙母庙站', addr: '梧州市万秀区桂林路75号', lng: 111.3126, lat: 23.4846, t: [4], intro: '始建于北宋的龙母庙，是岭南龙母文化的重要发源地，庙内龙母铜像与青石牌坊庄严肃穆，每年龙母诞吸引了粤港澳大批信众前来祈福。', img: '广西梧州龙母庙，中式庙宇建筑与古朴牌坊，香烟缭绕，传统文化纪实' },

  { name: '云天文化城', c: 'yulin', lvl: '4A', ticket: 120, season: '四季皆宜', open: '08:30-18:00', traffic: '玉林市区乘1路、8路至云天宫站', addr: '玉林市玉州区江滨路11号', lng: 110.1707, lat: 22.6229, t: [4], intro: '以中华传统文化为主题的大型仿古建筑群，主楼高108米，木雕、石雕与铜雕工艺精湛，园内奇石园林与博古藏品令人叹为观止。', img: '广西玉林云天文化城，宏伟仿古宫殿建筑与园林，飞檐斗拱，蓝天白云，气势恢宏' },
  { name: '大容山森林公园', c: 'yulin', lvl: '4A', ticket: 60, season: '四季皆宜', open: '08:00-17:30', traffic: '玉林市区乘班车至北流市民乐镇再转专线', addr: '玉林市北流市民乐镇', lng: 110.2843, lat: 22.8407, t: [0], intro: '桂东南最高峰，山顶草甸与风车阵相映成趣，冬可赏雾凇、夏可避暑，晨昏云海翻涌，是露营与观星的热门目的地。', img: '广西大容山高山草甸与白色风力发电机，云海翻涌，日出金光，航拍风光' },

  { name: '三娘湾', c: 'qinzhou', lvl: '4A', ticket: 0, season: '5-10月', open: '全天开放', traffic: '钦州市区乘21路公交至三娘湾站', addr: '钦州市钦南区犀牛脚镇', lng: 108.7362, lat: 21.7002, t: [1], intro: '国家一级保护动物中华白海豚的故乡，出海约半小时便可有机会邂逅粉色海豚，沙滩平缓、渔村质朴，是观豚与赶海的绝佳去处。', img: '广西钦州三娘湾海岸，中华白海豚跃出碧蓝海面，渔船与沙滩，阳光，海洋生态摄影' },
  { name: '八寨沟', c: 'qinzhou', lvl: '4A', ticket: 55, season: '4-10月', open: '08:30-17:30', traffic: '钦州市区乘班车至贵台镇再转景区车', addr: '钦州市钦北区贵台镇洞利村', lng: 108.3427, lat: 22.2132, t: [0, 3], intro: '原始森林中的溪谷秘境，溪流潺潺、飞瀑成群，八处山寨遗迹藏于林中，夏季可戏水纳凉，被誉为“广西的九寨沟”。', img: '广西八寨沟溪谷瀑布，清澈溪水与层叠小瀑布，热带雨林植被，绿意盎然' },

  { name: '白浪滩', c: 'fangchenggang', lvl: '4A', ticket: 0, season: '5-10月', open: '全天开放', traffic: '防城港市区乘班车至江山半岛约40分钟', addr: '防城港市防城区江山半岛', lng: 108.3097, lat: 21.5858, t: [1], intro: '因沙滩上黑白沙粒交织、浪花如白雪翻卷而得名，滩宽水浅、坡度平缓，是广西少见的天然海滨浴场，日落时分景色尤为壮美。', img: '广西防城港白浪滩日落，黑白沙粒沙滩与翻卷浪花，夕阳金光铺满海面，海滨风光' },
  { name: '东兴国门景区', c: 'fangchenggang', lvl: '4A', ticket: 0, season: '四季皆宜', open: '全天开放', traffic: '防城港乘班车至东兴市约1小时', addr: '防城港市东兴市新华路', lng: 107.9716, lat: 21.5432, t: [9], intro: '中越边境口岸城市的地标，巍峨的国门与北仑河大桥连接两岸，东兴口岸人流如织，越南风情街与京族三岛让边关之旅充满异域气息。', img: '广西东兴中越边境国门，庄严国门建筑与北仑河，边贸街市，晴朗天空，纪实摄影' },

  { name: '桂平西山', c: 'guigang', lvl: '4A', ticket: 45, season: '四季皆宜', open: '08:00-17:30', traffic: '桂平市区乘1路公交至西山景区', addr: '贵港市桂平市西山镇', lng: 110.0554, lat: 23.3895, t: [0, 4], intro: '以“石奇、树秀、茶香、泉甘”著称的佛教名山，龙华寺与洗石庵掩映于古松奇石间，乳泉水清冽甘甜，西山茶为广西名茶。', img: '广西桂平西山古寺与奇石，古松苍翠，晨钟暮鼓意境，中式山水人文摄影' },
  { name: '北回归线标志公园', c: 'guigang', lvl: '4A', ticket: 30, season: '四季皆宜', open: '08:30-17:30', traffic: '桂平市区乘专线车约30分钟', addr: '贵港市桂平市石咀镇小汶村', lng: 110.1397, lat: 23.4599, t: [7], intro: '北回归线穿过之地，园内标志塔高17.2米，夏至正午可见“立竿无影”奇观，是融天文科普与生态观光于一体的特色景区。', img: '广西北回归线标志塔，白色几何标志塔与蓝天，绿树环绕，天文科普地标摄影' },

  { name: '圣堂山', c: 'laibin', lvl: '4A', ticket: 70, season: '4-5月杜鹃花季', open: '08:00-17:00', traffic: '金秀县城乘专线车约1.5小时', addr: '来宾市金秀瑶族自治县六巷乡', lng: 110.0964, lat: 23.9647, t: [0], intro: '大瑶山主峰，海拔1979米，被誉为“广西最秀丽的山峰”。每年四五月万亩变色杜鹃铺满山脊，云海翻涌间宛如仙境。', img: '广西金秀圣堂山云海与漫山杜鹃花，山峰耸立云雾中，日出霞光，壮丽航拍' },
  { name: '象州温泉', c: 'laibin', lvl: '4A', ticket: 88, season: '10-次年4月', open: '09:00-23:00', traffic: '象州县城乘专线车约20分钟', addr: '来宾市象州县寺村镇', lng: 109.7052, lat: 23.9956, t: [8], intro: '泉水自地下深处涌出，水温常年保持在50℃以上，富含偏硅酸与多种微量元素，露天汤池隐于山林之间，是冬日康养放松的好去处。', img: '广西象州温泉露天汤池，热气氤氲的温泉池与山林，冬季暖意氛围，度假康养摄影' },

  // ---- 补充景区：桂林
  { name: '遇龙河', c: 'guilin', lvl: '4A', ticket: 0, season: '4-10月', open: '08:00-17:30', traffic: '阳朔县城乘公交至金龙桥码头，或骑行沿河游览', addr: '桂林市阳朔县白沙镇遇龙河景区', lng: 110.3542, lat: 24.7441, t: [0, 7], intro: '遇龙河是漓江支流，水质清澈、两岸田园与古桥相映，乘竹筏顺流而下可看骆驼过江、五指山等景观，被称为“小漓江”，是阳朔最惬意的慢游方式。', img: '广西阳朔遇龙河竹筏漂流，清澈河水与两岸田园古桥，喀斯特峰林，清晨薄雾，风光摄影' },
  { name: '独秀峰·靖江王城', c: 'guilin', lvl: '5A', ticket: 100, season: '四季皆宜', open: '08:00-18:00', traffic: '桂林市区乘1路、2路公交至靖江王城站', addr: '桂林市秀峰区王城路1号', lng: 110.3012, lat: 25.2821, t: [2, 4], intro: '明代靖江王府所在地，独秀峰平地拔起、孤峰独秀，王府城墙与承运殿保存完好，“桂林山水甲天下”名句即出自峰下石刻。', img: '桂林独秀峰与靖江王城古城墙，孤峰耸立，青砖城墙与古树，晴天建筑摄影' },
  { name: '兴坪古镇', c: 'guilin', lvl: '4A', ticket: 0, season: '四季皆宜', open: '全天开放', traffic: '阳朔乘班车至兴坪镇约40分钟', addr: '桂林市阳朔县兴坪镇', lng: 110.4917, lat: 24.9433, t: [2, 0], intro: '漓江畔的千年古镇，青石板街与老屋保留旧时模样，二十元人民币背景取景地就在镇外江边，傍晚可登老寨山俯瞰漓江大转弯。', img: '广西阳朔兴坪古镇漓江畔，青石板老街与老屋，远处喀斯特峰林，黄昏暖光，人文风光' },
  { name: '十里画廊', c: 'guilin', lvl: '4A', ticket: 0, season: '四季皆宜', open: '全天开放', traffic: '阳朔县城骑行或乘景区专线观光车', addr: '桂林市阳朔县高田镇', lng: 110.4572, lat: 24.7506, t: [0, 7], intro: '沿阳朔至月亮山的一段公路，两侧峰林、稻田与果园连绵，骑行其间如在画中穿行，可顺路游览月亮山、大榕树与蝴蝶泉。', img: '广西阳朔十里画廊田园公路，骑行者穿行于峰林稻田之间，喀斯特山水，阳光明媚' },
  { name: '古东瀑布', c: 'guilin', lvl: '4A', ticket: 100, season: '4-10月', open: '08:30-17:30', traffic: '桂林市区乘专线车至大圩镇约1小时', addr: '桂林市灵川县大圩镇古东村', lng: 110.4286, lat: 25.1289, t: [3], intro: '全国唯一可以攀爬的瀑布群，八级瀑布沿山势叠落，游客可穿草鞋逆流而上，夏季戏水消暑，森林覆盖率极高。', img: '广西古东瀑布群，游客攀爬瀑布戏水，层叠飞瀑与茂密森林，夏日清凉氛围' },
  { name: '猫儿山', c: 'guilin', lvl: '4A', ticket: 120, season: '4-10月', open: '08:00-17:00', traffic: '兴安县城乘班车至猫儿山景区约1.5小时', addr: '桂林市兴安县华江瑶族乡', lng: 110.4381, lat: 25.9012, t: [0], intro: '华南第一峰，海拔2141.5米，是漓江与资江的发源地，山顶原始森林与高山草甸交错，云海日出壮阔，有“一山有四季，十里不同天”之说。', img: '广西猫儿山高山云海日出，原始森林与草甸，云雾翻涌，壮阔山岳风光' },

  // ---- 补充景区：南宁
  { name: '大明山', c: 'nanning', lvl: '4A', ticket: 128, season: '4-10月', open: '08:00-17:00', traffic: '南宁市区乘班车至武鸣区再转景区专线', addr: '南宁市武鸣区两江镇', lng: 108.3512, lat: 23.3021, t: [0, 8], intro: '桂中名山，山体横亘如屏障，森林茂密、瀑布飞泻，夏季清凉宜人，山顶可看日出云海，是南宁周边避暑与徒步的热门去处。', img: '广西大明山云海日出，茂密森林与瀑布溪流，山峦叠嶂，航拍自然风光' },
  { name: '伊岭岩', c: 'nanning', lvl: '4A', ticket: 60, season: '四季皆宜', open: '08:30-17:30', traffic: '南宁市区乘公交至武鸣伊岭岩', addr: '南宁市武鸣区双桥镇伊岭村', lng: 108.2567, lat: 23.1412, t: [6, 4], intro: '喀斯特溶洞景观，洞内钟乳石形态各异，洞外壮乡风情园可看铜鼓与干栏建筑，是南宁近郊了解喀斯特地貌与壮族文化的窗口。', img: '广西伊岭岩溶洞，钟乳石与石笋在彩灯下晶莹剔透，壮乡风情，奇幻地下景观' },
  { name: '南宁园博园', c: 'nanning', lvl: '4A', ticket: 60, season: '四季皆宜', open: '09:00-18:00', traffic: '南宁地铁3号线平良立交站转公交', addr: '南宁市邕宁区蒲庙镇', lng: 108.4412, lat: 22.7302, t: [7], intro: '以“八桂风情”为主题的园林博览园，汇聚广西各地展园与东盟风情园，山水园林与花木景观丰富，适合亲子散步与拍照。', img: '南宁园博园园林景观，广西特色展园与湖水，花木繁盛，晴日航拍' },
  { name: '昆仑关战役旧址', c: 'nanning', lvl: '4A', ticket: 0, season: '四季皆宜', open: '09:00-17:00（周一闭馆）', traffic: '南宁市区乘班车至昆仑镇约1小时', addr: '南宁市兴宁区昆仑镇', lng: 108.6512, lat: 22.9756, t: [5], intro: '抗战时期昆仑关战役发生地，现存关楼、纪念塔与阵亡将士墓园，是国家级抗战纪念设施，也是爱国主义教育的重要基地。', img: '广西昆仑关战役纪念塔与关楼，庄严肃穆，松柏环绕，红色旅游纪念地摄影' },

  // ---- 补充景区：柳州
  { name: '程阳八寨', c: 'liuzhou', lvl: '4A', ticket: 60, season: '四季皆宜', open: '全天开放', traffic: '三江县城乘班车至程阳景区约40分钟', addr: '柳州市三江侗族自治县林溪镇', lng: 109.6234, lat: 25.7891, t: [4, 2], intro: '由八个侗族村寨组成，程阳永济桥为世界四大历史名桥之一，鼓楼、风雨桥与吊脚楼保存完好，可听侗族大歌、吃百家宴。', img: '广西三江程阳八寨侗族风雨桥与鼓楼，吊脚楼村寨，青山绿水，民族风情摄影' },
  { name: '百里柳江', c: 'liuzhou', lvl: '4A', ticket: 0, season: '四季皆宜', open: '全天开放（游船19:30-22:00）', traffic: '柳州市区沿江步行或乘游船', addr: '柳州市城中区滨江路', lng: 109.4189, lat: 24.3312, t: [0], intro: '柳江穿城而过，两岸峰林与城市灯火相映，夜游可看音乐喷泉、蟠龙山双塔与桥梁灯光，是柳州最具人气的城市夜景观。', img: '柳州百里柳江夜景，城市桥梁灯光与江面倒影，蟠龙山双塔，璀璨夜色航拍' },
  { name: '香桥岩', c: 'liuzhou', lvl: '4A', ticket: 60, season: '四季皆宜', open: '08:30-17:30', traffic: '鹿寨县城乘班车至中渡镇再转景区车', addr: '柳州市鹿寨县中渡镇', lng: 109.6654, lat: 24.5236, t: [6, 0], intro: '以天生桥与溶洞群为核心的喀斯特景区，香桥岩天生桥横跨溪谷，洞内钟乳石密布，周边田园与古村相映，清幽静谧。', img: '广西鹿寨香桥岩天生桥与溪谷，喀斯特溶洞入口，绿树环绕，清幽自然风光' },

  // ---- 补充景区：北海
  { name: '金海湾红树林', c: 'beihai', lvl: '4A', ticket: 60, season: '5-10月', open: '08:00-18:00', traffic: '北海市区乘公交至金海湾红树林景区', addr: '北海市银海区金海岸大道', lng: 109.1789, lat: 21.4523, t: [1], intro: '成片红树林生长于潮间带，涨潮时树冠浮于海面，落潮时露出盘根，可乘船观鸟、赶海拾贝，是认识滨海生态的天然课堂。', img: '广西北海金海湾红树林，潮间带红树林与滩涂，白鹭栖息，碧海蓝天，生态摄影' },
  { name: '冠头岭国家森林公园', c: 'beihai', lvl: '4A', ticket: 0, season: '四季皆宜', open: '全天开放', traffic: '北海市区乘公交至冠头岭站', addr: '北海市海城区冠头岭', lng: 109.0765, lat: 21.4567, t: [1, 0], intro: '北海市区唯一的山岭，森林覆盖、礁石临海，山顶灯塔与观景台可俯瞰北部湾，傍晚看日落与渔船归港，是本地人喜爱的休闲地。', img: '广西北海冠头岭海边礁石与灯塔，森林山岭，日落渔船归港，滨海风光摄影' },

  // ---- 补充景区：崇左
  { name: '花山岩画', c: 'chongzuo', lvl: '5A', ticket: 90, season: '四季皆宜', open: '08:00-17:30', traffic: '南宁乘班车至宁明县，转景区专线约2.5小时', addr: '崇左市宁明县城中镇耀达村', lng: 107.0665, lat: 22.2456, t: [4, 9], intro: '左江花山岩画是战国至东汉时期壮族先民骆越人的祭祀遗迹，崖壁上赭红色人形与铜鼓图案密集分布，已列入世界文化遗产名录。', img: '广西左江花山岩画，赭红色人形与铜鼓图案绘于临江崖壁，世界文化遗产，纪实摄影' },
  { name: '白头叶猴生态旅游区', c: 'chongzuo', lvl: '4A', ticket: 80, season: '四季皆宜', open: '08:30-17:30', traffic: '崇左市区乘班车至板利乡约1小时', addr: '崇左市江州区板利乡', lng: 107.5321, lat: 22.4312, t: [0], intro: '全球仅存于广西的左江石山，是白头叶猴的唯一栖息地，喀斯特峰丛间可观察猴群活动，兼具生态保护与科普教育价值。', img: '广西崇左白头叶猴在喀斯特石山崖壁活动，珍稀灵长类，生态保护摄影' },
  { name: '左江斜塔', c: 'chongzuo', lvl: '4A', ticket: 30, season: '四季皆宜', open: '08:30-17:00', traffic: '崇左市区乘公交至归龙塔站', addr: '崇左市江州区左江石湾', lng: 107.3512, lat: 22.4234, t: [2], intro: '始建于明代的归龙塔因建在江心石岛、地基不平而自然倾斜，塔身斜而不倒四百余年，与左江山水相映成趣，被誉为“左江斜塔”。', img: '广西崇左左江斜塔，古塔立于江心石岛，斜而不倒，江水环绕，人文风光摄影' },

  // ---- 补充景区：百色
  { name: '靖西鹅泉', c: 'baise', lvl: '4A', ticket: 50, season: '四季皆宜', open: '08:00-18:00', traffic: '靖西市区乘公交至鹅泉景区约15分钟', addr: '百色市靖西市新靖镇鹅泉村', lng: 106.5678, lat: 23.1789, t: [0, 7], intro: '归春河源头，泉水清澈见底、终年不涸，泉面古桥与青山倒影如画，周边稻田与壮族村寨交错，是靖西山水田园的代表景观。', img: '广西靖西鹅泉，清澈泉面与古桥倒影，青山稻田与壮族村寨，田园水墨风光' },
  { name: '凌云浩坤湖', c: 'baise', lvl: '4A', ticket: 60, season: '四季皆宜', open: '08:00-17:30', traffic: '凌云县城乘专线车约1小时', addr: '百色市凌云县伶站瑶族乡', lng: 106.5512, lat: 24.3521, t: [0], intro: '高山喀斯特湖泊，湖面开阔、群峰环抱，湖水碧绿如翡翠，可乘船游湖、环湖骑行，周边瑶寨与茶山增添人文气息。', img: '广西凌云浩坤湖，碧绿湖水与喀斯特群峰，环湖村寨与茶山，航拍湖光山色' },
  { name: '澄碧湖', c: 'baise', lvl: '4A', ticket: 0, season: '四季皆宜', open: '全天开放', traffic: '百色市区乘公交至澄碧湖水库', addr: '百色市右江区澄碧湖', lng: 106.6412, lat: 23.9523, t: [0], intro: '以澄碧河水库为核心的人工湖景区，湖湾曲折、林木葱郁，可垂钓、乘船与环湖散步，是百色市民周末休闲的“后花园”。', img: '广西百色澄碧湖，湖湾曲折与葱郁林木，游船点缀碧水，晴日休闲风光' },

  // ---- 补充景区：河池
  { name: '红水河第一湾', c: 'hechi', lvl: '4A', ticket: 60, season: '四季皆宜', open: '08:00-17:30', traffic: '大化县城乘班车至板升乡约1.5小时', addr: '河池市大化瑶族自治县板升乡', lng: 107.5321, lat: 23.8456, t: [0], intro: '红水河在此绕出巨大的“U”形弯道，两岸峰丛高耸、河湾碧绿，观景台可俯瞰全景，日出日落时分光影壮丽，是摄影爱好者的热门机位。', img: '广西大化红水河第一湾，巨大U形河湾环绕喀斯特峰丛，日出光影，震撼航拍' },
  { name: '环江牛角寨瀑布群', c: 'hechi', lvl: '4A', ticket: 60, season: '4-10月', open: '08:30-17:30', traffic: '环江县城乘班车至明伦镇再转景区车', addr: '河池市环江毛南族自治县明伦镇', lng: 108.2234, lat: 24.9456, t: [3], intro: '原始森林中的多级瀑布群，牛角寨瀑布分三级跌落，溪流、深潭与藤蔓交织，空气湿润清凉，是夏季避暑与徒步的好去处。', img: '广西环江牛角寨多级瀑布，飞瀑落入深潭，原始森林藤蔓环绕，清凉夏日氛围' },

  // ---- 补充景区：贺州
  { name: '玉石林', c: 'hezhou', lvl: '4A', ticket: 90, season: '四季皆宜', open: '08:00-17:30', traffic: '贺州市区乘公交至玉石林景区', addr: '贺州市平桂区黄田镇', lng: 111.5321, lat: 24.4321, t: [0, 6], intro: '由汉白玉石柱、石笋构成的石林景观，石峰洁白如玉、形态奇特，与周边喀斯特峰林形成鲜明对比，被誉为“岭南第一石林”。', img: '广西贺州玉石林，洁白汉白玉石柱石笋林立，奇特石林景观，蓝天白云，地质摄影' },
  { name: '贺州温泉', c: 'hezhou', lvl: '4A', ticket: 128, season: '10-次年4月', open: '09:00-23:00', traffic: '贺州市区乘专线车约40分钟', addr: '贺州市平桂区黄田镇路花村', lng: 111.5567, lat: 24.4512, t: [8], intro: '温泉出水温度高、富含多种矿物质，汤池依山而建、林木环绕，冬季泡汤暖意融融，是桂东地区知名的康养度假地。', img: '广西贺州温泉度假区，山林间热气氤氲的露天汤池，夜晚暖灯，康养度假氛围' },
  { name: '秀水状元村', c: 'hezhou', lvl: '4A', ticket: 40, season: '四季皆宜', open: '08:30-17:30', traffic: '富川县城乘班车至朝东镇约40分钟', addr: '贺州市富川瑶族自治县朝东镇秀水村', lng: 111.2234, lat: 24.9567, t: [2, 4], intro: '始建于唐代的古村落，因历代科举人才辈出而得名，状元楼、古戏台与明清民居沿溪而建，青砖黛瓦间透着书香与瑶乡风情。', img: '广西富川秀水状元村，明清古民居与状元楼沿溪而建，青砖黛瓦，古村人文摄影' },

  // ---- 补充景区：梧州
  { name: '白云山景区', c: 'wuzhou', lvl: '4A', ticket: 0, season: '四季皆宜', open: '06:00-22:00', traffic: '梧州市区乘公交至白云山公园', addr: '梧州市万秀区白云路', lng: 111.3212, lat: 23.4723, t: [0], intro: '梧州城中的森林公园，登顶可俯瞰西江与桂江交汇的鸳鸯江奇观，山间四恩寺、松涛观景台错落，是市民晨练与登高望远的去处。', img: '广西梧州白云山俯瞰鸳鸯江，西江桂江交汇，城市与青山，晨光中的登高视野' },
  { name: '石表山', c: 'wuzhou', lvl: '4A', ticket: 90, season: '4-10月', open: '08:00-17:30', traffic: '藤县县城乘班车至象棋镇再转景区车', addr: '梧州市藤县象棋镇道家村', lng: 110.9412, lat: 23.3321, t: [0, 3], intro: '丹霞地貌与低海拔云海相结合的山岳景区，石表山奇峰耸立，北流河环绕山脚，清晨云海翻涌、田园如画，可漂流、徒步与观日出。', img: '广西藤县石表山丹霞峰林与低海拔云海，北流河环绕，清晨日出，田园风光航拍' },

  // ---- 补充景区：玉林
  { name: '都峤山', c: 'yulin', lvl: '4A', ticket: 60, season: '四季皆宜', open: '08:00-17:30', traffic: '容县城乘公交至都峤山景区', addr: '玉林市容县石寨镇', lng: 110.5512, lat: 22.8567, t: [0, 4], intro: '道教名山，丹霞峰林间分布着众多岩洞与石刻，庆寿岩、白鹤洞等古迹保存完好，山势雄奇、林木葱郁，是桂东南登山访古的好去处。', img: '广西容县都峤山丹霞峰林与岩洞古寺，林木葱郁，道教名山，人文风光摄影' },
  { name: '谢鲁山庄', c: 'yulin', lvl: '4A', ticket: 40, season: '四季皆宜', open: '08:30-17:30', traffic: '陆川县城乘班车至乌石镇约30分钟', addr: '玉林市陆川县乌石镇谢鲁村', lng: 110.3012, lat: 22.2456, t: [2], intro: '建于民国时期的私家园林，依山而筑、亭台楼阁错落，园林布局精巧，楹联匾额众多，被誉为“岭南第一庄”，兼具建筑与园艺价值。', img: '广西陆川谢鲁山庄，依山而筑的民国园林亭台楼阁，曲径回廊，岭南建筑摄影' },

  // ---- 补充景区：钦州
  { name: '刘永福故居', c: 'qinzhou', lvl: '4A', ticket: 0, season: '四季皆宜', open: '09:00-17:00（周一闭馆）', traffic: '钦州市区乘公交至三宣堂站', addr: '钦州市钦南区板桂街', lng: 108.6234, lat: 21.9567, t: [5, 2], intro: '清末抗法名将刘永福的故居“三宣堂”，庭院深阔、建筑古朴，内设生平事迹陈列，是了解镇南关大捷与黑旗军历史的重要场所。', img: '广西钦州刘永福故居三宣堂，古朴庭院与岭南建筑，历史陈列，红色旅游纪实' },
  { name: '六峰山', c: 'qinzhou', lvl: '4A', ticket: 45, season: '四季皆宜', open: '08:00-17:30', traffic: '灵山县城乘公交至六峰山公园', addr: '钦州市灵山县灵城镇', lng: 109.2912, lat: 22.4234, t: [0], intro: '六座石峰拔地而起、排列如屏，山间岩洞与摩崖石刻众多，登顶可俯瞰灵山县城，是当地登高祈福与传统庙会活动的场所。', img: '广西灵山六峰山石峰排列如屏，摩崖石刻与岩洞，登高俯瞰县城，风光摄影' },

  // ---- 补充景区：防城港
  { name: '十万大山国家森林公园', c: 'fangchenggang', lvl: '4A', ticket: 60, season: '4-10月', open: '08:00-17:30', traffic: '上思县城乘班车至森林公园约1小时', addr: '防城港市上思县红旗林场', lng: 107.8512, lat: 21.9523, t: [0, 3], intro: '北热带季雨林保存完整，溪瀑众多、负氧离子含量高，林间步道可观赏板根、藤本与野生兰花，是避暑纳凉与森林康养胜地。', img: '广西十万大山原始季雨林，溪流瀑布与板根藤本，云雾缭绕，生态森林风光' },
  { name: '京岛金滩', c: 'fangchenggang', lvl: '4A', ticket: 0, season: '5-10月', open: '全天开放', traffic: '东兴市区乘公交至京岛旅游度假区', addr: '防城港市东兴市江平镇京族三岛', lng: 107.9912, lat: 21.5321, t: [1], intro: '京族聚居的海岛沙滩，沙质金黄细软、海水清澈，可看京族独弦琴表演、体验哈节民俗，傍晚赶海拾贝、看落日归帆。', img: '广西东兴京岛金滩，金黄沙滩与清澈海水，京族渔船与独弦琴，落日海滨风情' },

  // ---- 补充景区：贵港
  { name: '南山寺', c: 'guigang', lvl: '4A', ticket: 30, season: '四季皆宜', open: '08:00-17:30', traffic: '贵港市区乘公交至南山寺', addr: '贵港市港南区南山路', lng: 109.6123, lat: 23.0789, t: [4, 2], intro: '始建于宋代的岭南古刹，依山而建、殿宇庄严，寺周古树与摩崖石刻众多，香火绵延千年，是桂东南重要的佛教文化与祈福场所。', img: '广西贵港南山寺古刹，依山而建的殿宇与古树，摩崖石刻，香烟缭绕，人文摄影' },
  { name: '大藤峡', c: 'guigang', lvl: '4A', ticket: 80, season: '四季皆宜', open: '08:30-17:30', traffic: '桂平市区乘班车至大藤峡景区', addr: '贵港市桂平市南木镇', lng: 110.0234, lat: 23.4234, t: [0], intro: '黔江切割大瑶山形成的峡谷，江流湍急、两岸崖壁陡峭，乘船可赏峡谷风光与水利枢纽全景，周边瑶山梯田与村寨点缀。', img: '广西桂平大藤峡峡谷，黔江碧水与陡峭崖壁，水利枢纽与瑶山梯田，航拍风光' },

  // ---- 补充景区：来宾
  { name: '金秀莲花山', c: 'laibin', lvl: '4A', ticket: 80, season: '4-10月', open: '08:00-17:00', traffic: '金秀县城乘专线车约40分钟', addr: '来宾市金秀瑶族自治县金秀镇', lng: 110.1876, lat: 24.1321, t: [0, 4], intro: '大瑶山中的丹霞峰林，山峰形似莲花，石峰、峡谷与原始森林交错，瑶族村寨散落山间，可徒步观景、体验瑶医瑶浴。', img: '广西金秀莲花山丹霞峰林，山峰形似莲花，云雾与原始森林，瑶寨点缀，航拍风光' },
  { name: '忻城莫土司衙署', c: 'laibin', lvl: '4A', ticket: 50, season: '四季皆宜', open: '08:30-17:30', traffic: '忻城县城步行或乘公交至衙署', addr: '来宾市忻城县城关镇', lng: 108.6634, lat: 24.0678, t: [2, 4], intro: '全国现存规模最大的土司建筑群，始建于明代，衙署、祠堂与官邸保存完整，是研究壮族土司制度与建筑艺术的重要实物。', img: '广西忻城莫土司衙署，明代土司建筑群与庭院，青砖灰瓦，壮族历史文化纪实' },
  { name: '武宣百崖大峡谷', c: 'laibin', lvl: '4A', ticket: 60, season: '4-10月', open: '08:30-17:30', traffic: '武宣县城乘班车至东乡镇再转景区车', addr: '来宾市武宣县东乡镇', lng: 109.7123, lat: 23.6234, t: [3, 0], intro: '峡谷全长十余公里，溪流清澈、瀑布层叠，两岸崖壁与原始森林幽深，夏季可溯溪戏水，是桂中地区少见的峡谷生态景区。', img: '广西武宣百崖大峡谷，清澈溪流与层叠瀑布，两岸崖壁原始森林，溯溪生态风光' },
];

// ---------------------------------------------------------------- 官方线路
const ROUTES = [
  {
    title: '桂林山水经典3日游',
    city: 'guilin',
    days: 3,
    tags: '山水风光,溶洞奇观',
    budget: 900,
    crowd: '亲子,情侣',
    intro: '囊括漓江、象山、龙脊与阳朔西街的经典环线，一次看尽甲天下的桂林山水。',
    items: [
      [1, '象鼻山打卡桂林城徽，傍晚两江四湖看日月双塔夜景', 1],
      [0, '漓江竹筏漂流至阳朔，夜宿西街感受慢时光', 2],
      [2, '龙脊梯田看云海日出，午后返程', 3],
    ],
  },
  {
    title: '阳朔慢享4日游',
    city: 'guilin',
    days: 4,
    tags: '山水风光,古镇古村',
    budget: 1100,
    crowd: '情侣,朋友',
    intro: '不赶行程的阳朔慢旅行，乘船夜游、竹筏漂流、溶洞探秘与西街漫步一次集齐。',
    items: [
      [4, '两江四湖乘船看日月双塔，夜逛正阳步行街', 1],
      [0, '漓江精华段竹筏漂流，午后抵达阳朔', 2],
      [5, '银子岩探秘层楼式溶洞，看洁白钟乳石', 3],
      [3, '阳朔西街 citywalk，午后返程', 4],
    ],
  },
  {
    title: '桂林亲子欢乐5日游',
    city: 'guilin',
    days: 5,
    tags: '山水风光,溶洞奇观',
    budget: 1500,
    crowd: '亲子',
    intro: '节奏舒缓的亲子路线，游船、溶洞、梯田与古街交替安排，孩子大人都轻松。',
    items: [
      [4, '两江四湖亲子游船，看日月双塔夜景', 1],
      [1, '象山景区打卡城徽，江边喂鱼散步', 2],
      [5, '银子岩溶洞探秘，认识钟乳石成因', 3],
      [2, '龙脊梯田看灌水期镜面梯田，体验壮寨民宿', 4],
      [3, '阳朔西街尝小吃买手作，午后返程', 5],
    ],
  },
  {
    title: '南宁都市人文3日游',
    city: 'nanning',
    days: 3,
    tags: '民族民俗,古镇古村',
    budget: 700,
    crowd: '亲子,学生',
    intro: '以南宁为据点的人文短线，登青秀山看城景、逛民族博物馆、夜游三街两巷。',
    items: [
      [6, '青秀山登龙象塔俯瞰邕江全景，看苏铁园', 1],
      [7, '广西民族博物馆看铜鼓与民族服饰', 2],
      [8, '三街两巷逛百年骑楼老街，尝本地小吃', 3],
    ],
  },
  {
    title: '北部湾滨海5日游',
    city: 'beihai',
    days: 5,
    tags: '滨海海岛,古镇古村',
    budget: 1600,
    crowd: '亲子,情侣',
    intro: '从北海银滩到涠洲岛，再到钦州三娘湾与防城港白浪滩，一路逐浪北部湾。',
    items: [
      [14, '北海银滩戏浪观日落，夜逛百年骑楼老街', 1],
      [13, '登涠洲岛环岛骑行，看火山地貌与五彩滩日落', 2],
      [15, '涠洲岛早起看日出后返北海，逛老街尝海鲜', 3],
      [31, '三娘湾出海寻中华白海豚，品尝海鲜大餐', 4],
      [33, '防城港白浪滩看日落，江山半岛漫步', 5],
    ],
  },
  {
    title: '边关秘境4日游',
    city: 'chongzuo',
    days: 4,
    tags: '瀑布峡谷,边关风情',
    budget: 1300,
    crowd: '朋友,独行',
    intro: '深入中越边关，探访跨国瀑布、明仕田园与通灵大峡谷的隐秘山水。',
    items: [
      [16, '德天跨国瀑布看三叠飞泻，中越边贸街市巡游', 1],
      [17, '明仕田园竹筏漂流，穿行喀斯特田园', 2],
      [19, '通灵大峡谷徒步，看188米高瀑布', 3],
      [18, '友谊关登关楼，感受千年边关历史', 4],
    ],
  },
  {
    title: '长寿康养·红水河4日游',
    city: 'hechi',
    days: 4,
    tags: '温泉康养,民族民俗',
    budget: 1000,
    crowd: '中老年,亲子',
    intro: '探访世界长寿之乡巴马，乘船游三门海天窗，听刘三姐山歌，最后泡汤放松。',
    items: [
      [22, '巴马长寿村访百岁老人，探秘长寿密码', 1],
      [23, '三门海乘船游天窗溶洞，碧水如翡翠', 2],
      [24, '刘三姐故里听山歌，体验壮族风情', 3],
      [38, '象州温泉泡汤放松，洗去一路疲惫', 4],
    ],
  },
  {
    title: '贺州古镇森林4日游',
    city: 'hezhou',
    days: 4,
    tags: '古镇古村,山水风光',
    budget: 800,
    crowd: '情侣,独行',
    intro: '黄姚古镇的青石板、姑婆山的云海瀑布，再到梧州骑楼城与龙母庙，慢游桂东。',
    items: [
      [25, '黄姚古镇漫步青石板路，夜宿古镇客栈', 1],
      [26, '姑婆山看云海瀑布，吸氧洗肺', 2],
      [27, '梧州骑楼城 citywalk，尝龟苓膏', 3],
      [28, '龙母庙祈福，午后返程', 4],
    ],
  },
  {
    title: '红色边关研学3日游',
    city: 'baise',
    days: 3,
    tags: '红色旅游,边关风情',
    budget: 700,
    crowd: '学生,亲子',
    intro: '以百色起义纪念园为起点，穿越大石围天坑与通灵大峡谷，红色教育与地质奇观兼顾。',
    items: [
      [21, '百色起义纪念园重温红色历史', 1],
      [20, '大石围天坑群俯瞰天坑奇观', 2],
      [19, '通灵大峡谷徒步观瀑，结束行程', 3],
    ],
  },
  {
    title: '桂东山水温泉4日游',
    city: 'laibin',
    days: 4,
    tags: '温泉康养,山水风光',
    budget: 900,
    crowd: '中老年,亲子',
    intro: '圣堂山赏杜鹃云海、象州温泉泡汤，再访桂平西山古寺与北回归线标志塔。',
    items: [
      [37, '圣堂山看万亩杜鹃与云海', 1],
      [38, '山下泡象州温泉，康养放松', 2],
      [35, '桂平西山访古寺，品西山茶', 3],
      [36, '北回归线标志公园看“立竿无影”', 4],
    ],
  },
];

// ---------------------------------------------------------------- 组装 SQL
const L = [];
L.push('-- ============================================================');
L.push('-- 广西风景导览系统 数据库初始化脚本');
L.push('-- 由 tools/gen-init-sql.js 自动生成，请勿手动修改');
L.push('-- 兼容 MySQL 5.7 / 8.0');
L.push('-- ============================================================');
L.push('');
L.push('SET NAMES utf8mb4;');
L.push('SET FOREIGN_KEY_CHECKS = 0;');
L.push('');
L.push('DROP DATABASE IF EXISTS `gx_tour`;');
L.push("CREATE DATABASE `gx_tour` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;");
L.push('USE `gx_tour`;');
L.push('');
L.push(`-- ---------- 1. 地市表 ----------`);
L.push(`CREATE TABLE \`city\` (
  \`id\`           INT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  \`name\`         VARCHAR(32)  NOT NULL                COMMENT '地市名称',
  \`code\`         VARCHAR(16)  NOT NULL                COMMENT '行政区划代码',
  \`map_path_key\` VARCHAR(32)  NOT NULL                COMMENT '对应前端 SVG path 的 id',
  \`lng\`          DECIMAL(10,6) NOT NULL               COMMENT '经度',
  \`lat\`          DECIMAL(10,6) NOT NULL               COMMENT '纬度',
  \`intro\`        VARCHAR(255) DEFAULT NULL            COMMENT '城市简介',
  \`sort\`         INT          NOT NULL DEFAULT 0      COMMENT '排序',
  PRIMARY KEY (\`id\`),
  UNIQUE KEY \`uk_city_code\` (\`code\`),
  UNIQUE KEY \`uk_city_map_key\` (\`map_path_key\`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='地市表';`);
L.push('');
L.push(`-- ---------- 2. 主题标签表 ----------`);
L.push(`CREATE TABLE \`theme_tag\` (
  \`id\`   INT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  \`name\` VARCHAR(16)  NOT NULL                COMMENT '标签名称',
  \`icon\` VARCHAR(32)  DEFAULT NULL            COMMENT '图标标识',
  \`sort\` INT          NOT NULL DEFAULT 0      COMMENT '排序',
  PRIMARY KEY (\`id\`),
  UNIQUE KEY \`uk_tag_name\` (\`name\`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='主题标签表';`);
L.push('');
L.push(`-- ---------- 3. 景点表 ----------`);
L.push(`CREATE TABLE \`scenic_spot\` (
  \`id\`             INT UNSIGNED  NOT NULL AUTO_INCREMENT COMMENT '主键',
  \`name\`           VARCHAR(64)   NOT NULL                COMMENT '景点名称',
  \`city_id\`        INT UNSIGNED  NOT NULL                COMMENT '所属地市',
  \`cover_url\`      VARCHAR(512)  DEFAULT NULL            COMMENT '封面图',
  \`intro\`          VARCHAR(1000) DEFAULT NULL            COMMENT '景点简介',
  \`best_season\`    VARCHAR(32)   DEFAULT NULL            COMMENT '最佳季节(展示文案)',
  \`season_tags\`    VARCHAR(32)   DEFAULT NULL            COMMENT '季节标签(春,夏,秋,冬 逗号分隔,用于筛选)',
  \`ticket\`         DECIMAL(8,2)  NOT NULL DEFAULT 0      COMMENT '门票价格(元)',
  \`open_time\`      VARCHAR(64)   DEFAULT NULL            COMMENT '开放时间',
  \`traffic\`        VARCHAR(255)  DEFAULT NULL            COMMENT '交通指引',
  \`address\`        VARCHAR(128)  DEFAULT NULL            COMMENT '详细地址',
  \`level\`          VARCHAR(16)   DEFAULT NULL            COMMENT '景区等级',
  \`lng\`            DECIMAL(10,6) DEFAULT NULL            COMMENT '经度',
  \`lat\`            DECIMAL(10,6) DEFAULT NULL            COMMENT '纬度',
  \`status\`         TINYINT       NOT NULL DEFAULT 1      COMMENT '状态 1上架 0下架',
  \`views\`          INT UNSIGNED  NOT NULL DEFAULT 0      COMMENT '浏览量',
  \`favorite_count\` INT UNSIGNED  NOT NULL DEFAULT 0      COMMENT '收藏量',
  \`created_at\`     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  \`updated_at\`     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (\`id\`),
  KEY \`idx_spot_city\` (\`city_id\`),
  KEY \`idx_spot_status\` (\`status\`),
  KEY \`idx_spot_views\` (\`views\`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='景点表';`);
L.push('');
L.push(`-- ---------- 4. 景点图片表 ----------`);
L.push(`CREATE TABLE \`spot_image\` (
  \`id\`      INT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  \`spot_id\` INT UNSIGNED NOT NULL                COMMENT '景点ID',
  \`url\`     VARCHAR(512) NOT NULL                COMMENT '图片地址',
  \`sort\`    INT          NOT NULL DEFAULT 0      COMMENT '排序',
  PRIMARY KEY (\`id\`),
  KEY \`idx_img_spot\` (\`spot_id\`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='景点图片表';`);
L.push('');
L.push(`-- ---------- 5. 景点-标签关联表 ----------`);
L.push(`CREATE TABLE \`spot_tag\` (
  \`id\`      INT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  \`spot_id\` INT UNSIGNED NOT NULL                COMMENT '景点ID',
  \`tag_id\`  INT UNSIGNED NOT NULL                COMMENT '标签ID',
  PRIMARY KEY (\`id\`),
  UNIQUE KEY \`uk_spot_tag\` (\`spot_id\`, \`tag_id\`),
  KEY \`idx_st_tag\` (\`tag_id\`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='景点标签关联表';`);
L.push('');
L.push(`-- ---------- 6. 用户表 ----------`);
L.push(`CREATE TABLE \`user\` (
  \`id\`         INT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  \`username\`   VARCHAR(32)  NOT NULL                COMMENT '登录账号',
  \`password\`   VARCHAR(128) NOT NULL                COMMENT 'BCrypt 密码',
  \`nickname\`   VARCHAR(32)  DEFAULT NULL            COMMENT '昵称',
  \`avatar\`     VARCHAR(512) DEFAULT NULL            COMMENT '头像',
  \`phone\`      VARCHAR(20)  DEFAULT NULL            COMMENT '手机号',
  \`openid\`     VARCHAR(64)  DEFAULT NULL            COMMENT '微信小程序 openid',
  \`gender\`     TINYINT      DEFAULT NULL            COMMENT '性别 1男 2女 0未知',
  \`points\`     INT UNSIGNED NOT NULL DEFAULT 0      COMMENT '积分',
  \`role\`       VARCHAR(16)  NOT NULL DEFAULT 'USER' COMMENT '角色 USER/ADMIN',
  \`status\`     TINYINT      NOT NULL DEFAULT 1      COMMENT '状态 1正常 0禁用',
  \`created_at\` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
  PRIMARY KEY (\`id\`),
  UNIQUE KEY \`uk_user_name\` (\`username\`),
  UNIQUE KEY \`uk_user_openid\` (\`openid\`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';`);
L.push('');
L.push(`-- ---------- 7. 收藏表 ----------`);
L.push(`CREATE TABLE \`favorite\` (
  \`id\`         INT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  \`user_id\`    INT UNSIGNED NOT NULL                COMMENT '用户ID',
  \`spot_id\`    INT UNSIGNED NOT NULL                COMMENT '景点ID',
  \`created_at\` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
  PRIMARY KEY (\`id\`),
  UNIQUE KEY \`uk_user_spot\` (\`user_id\`, \`spot_id\`),
  KEY \`idx_fav_spot\` (\`spot_id\`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收藏表';`);
L.push('');
L.push(`-- ---------- 8. 线路表 ----------`);
L.push(`CREATE TABLE \`route\` (
  \`id\`          INT UNSIGNED  NOT NULL AUTO_INCREMENT COMMENT '主键',
  \`user_id\`     INT UNSIGNED  DEFAULT NULL            COMMENT '创建者(官方线路为空)',
  \`title\`       VARCHAR(64)   NOT NULL                COMMENT '线路标题',
  \`days\`        INT           NOT NULL DEFAULT 1      COMMENT '行程天数',
  \`cover_url\`   VARCHAR(512)  DEFAULT NULL            COMMENT '封面图',
  \`intro\`       VARCHAR(500)  DEFAULT NULL            COMMENT '线路简介',
  \`tags\`        VARCHAR(128)  DEFAULT NULL            COMMENT '线路标签，逗号分隔',
  \`budget\`      DECIMAL(10,2) DEFAULT NULL            COMMENT '人均预算(元)',
  \`crowd\`       VARCHAR(64)   DEFAULT NULL            COMMENT '适合人群，逗号分隔',
  \`city_id\`     INT UNSIGNED  DEFAULT NULL            COMMENT '主要目的地城市',
  \`is_official\` TINYINT       NOT NULL DEFAULT 0      COMMENT '是否官方推荐 1是 0否',
  \`views\`       INT UNSIGNED  NOT NULL DEFAULT 0      COMMENT '浏览量',
  \`created_at\`  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (\`id\`),
  KEY \`idx_route_user\` (\`user_id\`),
  KEY \`idx_route_official\` (\`is_official\`),
  KEY \`idx_route_city\` (\`city_id\`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='线路表';`);
L.push('');
L.push(`-- ---------- 9. 线路明细表 ----------`);
L.push(`CREATE TABLE \`route_item\` (
  \`id\`        INT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  \`route_id\`  INT UNSIGNED NOT NULL                COMMENT '线路ID',
  \`spot_id\`   INT UNSIGNED NOT NULL                COMMENT '景点ID',
  \`day_index\` INT          NOT NULL DEFAULT 1      COMMENT '第几天',
  \`sort\`      INT          NOT NULL DEFAULT 0      COMMENT '当天顺序',
  \`note\`      VARCHAR(255) DEFAULT NULL            COMMENT '行程备注',
  PRIMARY KEY (\`id\`),
  KEY \`idx_item_route\` (\`route_id\`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='线路明细表';`);
L.push('');
L.push(`-- ---------- 10. 评论表 ----------`);
L.push(`CREATE TABLE \`comment\` (
  \`id\`         INT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  \`user_id\`    INT UNSIGNED NOT NULL                COMMENT '用户ID',
  \`spot_id\`    INT UNSIGNED NOT NULL                COMMENT '景点ID',
  \`content\`    VARCHAR(500) NOT NULL                COMMENT '评论内容',
  \`rating\`     TINYINT      NOT NULL DEFAULT 5      COMMENT '评分 1-5',
  \`status\`     TINYINT      NOT NULL DEFAULT 1      COMMENT '状态 1显示 0隐藏',
  \`created_at\` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评论时间',
  PRIMARY KEY (\`id\`),
  KEY \`idx_cmt_spot\` (\`spot_id\`),
  KEY \`idx_cmt_user\` (\`user_id\`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论表';`);
L.push('');
L.push(`-- ---------- 11. 打卡记录表 ----------`);
L.push(`CREATE TABLE \`checkin\` (
  \`id\`         INT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  \`user_id\`    INT UNSIGNED NOT NULL                COMMENT '用户ID',
  \`spot_id\`    INT UNSIGNED NOT NULL                COMMENT '景点ID',
  \`note\`       VARCHAR(255) DEFAULT NULL            COMMENT '打卡随笔',
  \`created_at\` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '打卡时间',
  PRIMARY KEY (\`id\`),
  UNIQUE KEY \`uk_ci_user_spot\` (\`user_id\`, \`spot_id\`),
  KEY \`idx_ci_spot\` (\`spot_id\`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='打卡记录表';`);
L.push('');
L.push(`-- ---------- 12. 浏览足迹表 ----------`);
L.push(`CREATE TABLE \`browse_history\` (
  \`id\`        INT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  \`user_id\`   INT UNSIGNED NOT NULL                COMMENT '用户ID',
  \`spot_id\`   INT UNSIGNED NOT NULL                COMMENT '景点ID',
  \`viewed_at\` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '最近浏览时间',
  PRIMARY KEY (\`id\`),
  UNIQUE KEY \`uk_bh_user_spot\` (\`user_id\`, \`spot_id\`),
  KEY \`idx_bh_user_time\` (\`user_id\`, \`viewed_at\`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='浏览足迹表';`);
L.push('');
L.push(`-- ---------- 13. 评论点赞表 ----------`);
L.push(`CREATE TABLE \`comment_like\` (
  \`id\`         INT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  \`user_id\`    INT UNSIGNED NOT NULL                COMMENT '用户ID',
  \`comment_id\` INT UNSIGNED NOT NULL                COMMENT '评论ID',
  \`created_at\` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
  PRIMARY KEY (\`id\`),
  UNIQUE KEY \`uk_cl_user_comment\` (\`user_id\`, \`comment_id\`),
  KEY \`idx_cl_comment\` (\`comment_id\`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论点赞表';`);
L.push('');
L.push(`-- ---------- 14. 旅行笔记(游记)表 ----------`);
L.push(`CREATE TABLE \`travel_note\` (
  \`id\`         INT UNSIGNED  NOT NULL AUTO_INCREMENT COMMENT '主键',
  \`user_id\`    INT UNSIGNED  NOT NULL                COMMENT '作者用户ID',
  \`spot_id\`    INT UNSIGNED  DEFAULT NULL            COMMENT '关联景点(可空)',
  \`title\`      VARCHAR(64)   NOT NULL                COMMENT '笔记标题',
  \`content\`    TEXT                                  COMMENT '正文内容',
  \`cover_url\`  VARCHAR(512)  DEFAULT NULL            COMMENT '封面图',
  \`images\`     VARCHAR(2000) DEFAULT NULL            COMMENT '配图,逗号分隔',
  \`like_count\` INT UNSIGNED  NOT NULL DEFAULT 0      COMMENT '点赞数',
  \`views\`      INT UNSIGNED  NOT NULL DEFAULT 0      COMMENT '浏览量',
  \`status\`     TINYINT       NOT NULL DEFAULT 1      COMMENT '状态 1显示 0隐藏',
  \`created_at\` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
  PRIMARY KEY (\`id\`),
  KEY \`idx_note_user\` (\`user_id\`),
  KEY \`idx_note_spot\` (\`spot_id\`),
  KEY \`idx_note_time\` (\`created_at\`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='旅行笔记表';`);
L.push('');
L.push(`-- ---------- 15. 笔记点赞表 ----------`);
L.push(`CREATE TABLE \`note_like\` (
  \`id\`         INT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  \`user_id\`    INT UNSIGNED NOT NULL                COMMENT '用户ID',
  \`note_id\`    INT UNSIGNED NOT NULL                COMMENT '笔记ID',
  \`created_at\` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
  PRIMARY KEY (\`id\`),
  UNIQUE KEY \`uk_nl_user_note\` (\`user_id\`, \`note_id\`),
  KEY \`idx_nl_note\` (\`note_id\`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='笔记点赞表';`);
L.push('');
L.push(`-- ---------- 16. 门票订单表 ----------`);
L.push(`CREATE TABLE \`ticket_order\` (
  \`id\`            INT UNSIGNED  NOT NULL AUTO_INCREMENT COMMENT '主键',
  \`user_id\`       INT UNSIGNED  NOT NULL                COMMENT '下单用户ID',
  \`spot_id\`       INT UNSIGNED  NOT NULL                COMMENT '景点ID',
  \`visit_date\`    DATE          NOT NULL                COMMENT '游玩日期',
  \`quantity\`      INT           NOT NULL DEFAULT 1      COMMENT '购票数量',
  \`total_price\`   DECIMAL(10,2) NOT NULL DEFAULT 0      COMMENT '订单总价',
  \`contact_name\`  VARCHAR(32)   DEFAULT NULL            COMMENT '联系人',
  \`contact_phone\` VARCHAR(20)   DEFAULT NULL            COMMENT '联系电话',
  \`status\`        TINYINT       NOT NULL DEFAULT 0      COMMENT '状态 0待使用 1已使用 2已取消',
  \`remark\`        VARCHAR(255)  DEFAULT NULL            COMMENT '备注',
  \`created_at\`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '下单时间',
  PRIMARY KEY (\`id\`),
  KEY \`idx_order_user\` (\`user_id\`),
  KEY \`idx_order_spot\` (\`spot_id\`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='门票订单表';`);
L.push('');
L.push(`-- ---------- 17. 签到记录表 ----------`);
L.push(`CREATE TABLE \`sign_in\` (
  \`id\`         INT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  \`user_id\`    INT UNSIGNED NOT NULL                COMMENT '用户ID',
  \`sign_date\`  DATE         NOT NULL                COMMENT '签到日期',
  \`points\`     INT          NOT NULL DEFAULT 0      COMMENT '本次获得积分',
  \`created_at\` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '签到时间',
  PRIMARY KEY (\`id\`),
  UNIQUE KEY \`uk_sign_user_date\` (\`user_id\`, \`sign_date\`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='签到记录表';`);
L.push('');
L.push(`-- ---------- 18. 景区公告表 ----------`);
L.push(`CREATE TABLE \`notice\` (
  \`id\`         INT UNSIGNED  NOT NULL AUTO_INCREMENT COMMENT '主键',
  \`title\`      VARCHAR(64)   NOT NULL                COMMENT '公告标题',
  \`content\`    VARCHAR(1000) DEFAULT NULL            COMMENT '公告正文',
  \`type\`       VARCHAR(16)   NOT NULL DEFAULT 'notice' COMMENT '类型 notice公告/activity活动/traffic交通',
  \`level\`      TINYINT       NOT NULL DEFAULT 1      COMMENT '重要级别 1普通 2重要',
  \`spot_id\`    INT UNSIGNED  DEFAULT NULL            COMMENT '关联景点',
  \`city_id\`    INT UNSIGNED  DEFAULT NULL            COMMENT '关联地市',
  \`status\`     TINYINT       NOT NULL DEFAULT 1      COMMENT '状态 1发布 0下架',
  \`publish_at\` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
  PRIMARY KEY (\`id\`),
  KEY \`idx_notice_time\` (\`publish_at\`),
  KEY \`idx_notice_spot\` (\`spot_id\`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='景区公告表';`);
L.push('');
L.push(`-- ---------- 19. 用户偏好表 ----------`);
L.push(`CREATE TABLE \`user_preference\` (
  \`id\`         INT UNSIGNED  NOT NULL AUTO_INCREMENT COMMENT '主键',
  \`user_id\`    INT UNSIGNED  NOT NULL                COMMENT '用户ID',
  \`tags\`       VARCHAR(128)  DEFAULT NULL            COMMENT '偏好标签，逗号分隔',
  \`days\`       INT           DEFAULT NULL            COMMENT '期望天数',
  \`budget\`     DECIMAL(10,2) DEFAULT NULL            COMMENT '人均预算(元)',
  \`crowd\`      VARCHAR(16)   DEFAULT NULL            COMMENT '出行人群',
  \`city_id\`    INT UNSIGNED  DEFAULT NULL            COMMENT '意向城市',
  \`created_at\` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  \`updated_at\` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (\`id\`),
  UNIQUE KEY \`uk_pref_user\` (\`user_id\`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户偏好表';`);
L.push('');

// ---- 城市数据
L.push('-- ---------- 种子数据：地市 ----------');
L.push('INSERT INTO `city` (`id`,`name`,`code`,`map_path_key`,`lng`,`lat`,`intro`,`sort`) VALUES');
L.push(
  CITIES.map((c, i) => `(${i + 1}, ${esc(c.name)}, ${esc(c.code)}, ${esc(c.key)}, ${num(c.lng)}, ${num(c.lat)}, ${esc(c.intro)}, ${i + 1})`).join(',\n') + ';'
);
L.push('');

// ---- 标签
L.push('-- ---------- 种子数据：主题标签 ----------');
L.push('INSERT INTO `theme_tag` (`id`,`name`,`icon`,`sort`) VALUES');
L.push(TAGS.map((t, i) => `(${i + 1}, ${esc(t.name)}, ${esc(t.icon)}, ${i + 1})`).join(',\n') + ';');
L.push('');

const cityId = {};
CITIES.forEach((c, i) => (cityId[c.key] = i + 1));

// ---- 景点 + 图片 + 标签
const spotRows = [];
const imgRows = [];
const tagRows = [];
SPOTS.forEach((s, i) => {
  const id = i + 1;
  const coverUrl = LOCAL_COVER_IDS.has(id) ? LOCAL_IMG(`spot-${id}.jpg`) : LOCAL_IMG(themeOfSpot(s));
  spotRows.push(
    `(${id}, ${esc(s.name)}, ${cityId[s.c]}, ${esc(coverUrl)}, ${esc(s.intro)}, ${esc(s.season)}, ${esc(deriveSeasons(s.season))}, ${num(s.ticket)}, ${esc(s.open)}, ${esc(s.traffic)}, ${esc(s.addr)}, ${esc(s.lvl)}, ${num(s.lng)}, ${num(s.lat)}, 1, ${(SPOTS.length - i) * 137 + 260}, ${(SPOTS.length - i) * 9 + 12}, NOW(), NOW())`
  );
  // 8 张图：封面 + 轮换主题图，保证每个景点都有可正常加载的配图
  const start = id % THEMES.length;
  const ordered = THEMES.slice(start).concat(THEMES.slice(0, start));
  const gallery = [coverUrl, ...ordered.filter((u) => u !== coverUrl)].slice(0, 8);
  gallery.forEach((url, k) => imgRows.push(`(${id * 10 + k + 1}, ${id}, ${esc(url)}, ${k + 1})`));
  s.t.forEach((ti) => tagRows.push(`(${id * 100 + ti + 1}, ${id}, ${ti + 1})`));
});

L.push('-- ---------- 种子数据：景点 ----------');
L.push('INSERT INTO `scenic_spot` (`id`,`name`,`city_id`,`cover_url`,`intro`,`best_season`,`season_tags`,`ticket`,`open_time`,`traffic`,`address`,`level`,`lng`,`lat`,`status`,`views`,`favorite_count`,`created_at`,`updated_at`) VALUES');
L.push(spotRows.join(',\n') + ';');
L.push('');
L.push('-- ---------- 种子数据：景点图片 ----------');
L.push('INSERT INTO `spot_image` (`id`,`spot_id`,`url`,`sort`) VALUES');
L.push(imgRows.join(',\n') + ';');
L.push('');
L.push('-- ---------- 种子数据：景点标签 ----------');
L.push('INSERT INTO `spot_tag` (`id`,`spot_id`,`tag_id`) VALUES');
L.push(tagRows.join(',\n') + ';');
L.push('');

// ---- 官方线路
const routeRows = [];
const routeItemRows = [];
ROUTES.forEach((r, i) => {
  const rid = i + 1;
  routeRows.push(
    `(${rid}, NULL, ${esc(r.title)}, ${r.days}, ${esc(LOCAL_IMG(themeOfSpot(SPOTS[r.items[0][0]])))}, ${esc(r.intro)}, ${esc(r.tags)}, ${num(r.budget)}, ${esc(r.crowd)}, ${cityId[r.city]}, 1, ${(ROUTES.length - i) * 520 + 300}, NOW())`
  );
  let sort = 0;
  r.items.forEach(([spotIdx, note, day]) => {
    routeItemRows.push(`(${rid * 100 + sort}, ${rid}, ${spotIdx + 1}, ${day}, ${sort}, ${esc(note)})`);
    sort += 1;
  });
});
L.push('-- ---------- 种子数据：官方推荐线路 ----------');
L.push('INSERT INTO `route` (`id`,`user_id`,`title`,`days`,`cover_url`,`intro`,`tags`,`budget`,`crowd`,`city_id`,`is_official`,`views`,`created_at`) VALUES');
L.push(routeRows.join(',\n') + ';');
L.push('');
L.push('INSERT INTO `route_item` (`id`,`route_id`,`spot_id`,`day_index`,`sort`,`note`) VALUES');
L.push(routeItemRows.join(',\n') + ';');
L.push('');
L.push('-- ---------- 种子数据：演示账号推荐偏好 ----------');
L.push('INSERT INTO `user_preference` (`id`,`user_id`,`tags`,`days`,`budget`,`crowd`,`city_id`) VALUES');
L.push(`(1, 2, ${esc('山水风光,古镇古村')}, 3, 1000.00, ${esc('情侣')}, ${cityId.guilin});`);
L.push('');

// ---- 评论 / 打卡 / 足迹 / 游记笔记（演示账号 id=2 demo、id=1 admin）
L.push('-- ---------- 种子数据：景点评论 ----------');
L.push('INSERT INTO `comment` (`id`,`user_id`,`spot_id`,`content`,`rating`,`status`,`created_at`) VALUES');
const COMMENT_ROWS = [
  [1, 1, '清晨的漓江太美了，竹筏缓缓划过，两岸峰林倒映水中，值回票价！', 5, 2],
  [1, 2, '建议赶早班船出发，避开人流，江面光线也最柔和。', 5, 6],
  [3, 2, '灌水期的梯田像一面面镜子，日出云海很震撼，山路有点绕记得备晕车药。', 5, 5],
  [7, 1, '南宁的城市绿肺，春季桃花最美，登龙象塔可以俯瞰邕江全景。', 4, 9],
  [14, 2, '火山地貌很有特色，环岛骑行看五彩滩日落，海鲜也新鲜实惠。', 5, 3],
  [14, 1, '记得提前订好往返船票，岛上旺季住宿比较紧张。', 4, 4],
  [17, 2, '雨季水量大，三叠瀑布气势磅礴，跨国打卡很有意思。', 5, 7],
  [5, 1, '夜游日月双塔，灯光倒映湖面，桂林的夜色很温柔。', 5, 11],
  [8, 2, '铜鼓造型的建筑很出片，民族文化展内容扎实，关键还免费。', 4, 13],
  [2, 1, '桂林城徽，傍晚过来可以和日月双塔夜景一起安排。', 4, 15],
];
L.push(
  COMMENT_ROWS.map(
    ([spotId, userId, content, rating, daysAgo], i) =>
      `(${i + 1}, ${userId}, ${spotId}, ${esc(content)}, ${rating}, 1, DATE_SUB(NOW(), INTERVAL ${daysAgo} DAY))`
  ).join(',\n') + ';'
);
L.push('');
L.push('-- ---------- 种子数据：打卡记录（演示账号） ----------');
L.push('INSERT INTO `checkin` (`id`,`user_id`,`spot_id`,`note`,`created_at`) VALUES');
const CHECKIN_ROWS = [
  [2, 1, '终于见到传说中的百里画廊，江风很舒服。', 2],
  [2, 3, '灌水期的龙脊像天空之镜，值得爬上来。', 5],
  [2, 7, '青秀山半日游，出片率很高。', 9],
  [2, 14, '环岛骑行第一天，火山岛的海真的蓝。', 3],
];
L.push(
  CHECKIN_ROWS.map(
    ([userId, spotId, note, daysAgo], i) => `(${i + 1}, ${userId}, ${spotId}, ${esc(note)}, DATE_SUB(NOW(), INTERVAL ${daysAgo} DAY))`
  ).join(',\n') + ';'
);
L.push('');
L.push('-- ---------- 种子数据：浏览足迹（演示账号） ----------');
L.push('INSERT INTO `browse_history` (`id`,`user_id`,`spot_id`,`viewed_at`) VALUES');
const HISTORY_ROWS = [
  [2, 1, 1],
  [2, 3, 2],
  [2, 14, 3],
  [2, 17, 4],
  [2, 7, 5],
  [2, 2, 2],
  [2, 4, 6],
  [1, 1, 1],
];
L.push(
  HISTORY_ROWS.map(
    ([userId, spotId, daysAgo], i) => `(${i + 1}, ${userId}, ${spotId}, DATE_SUB(NOW(), INTERVAL ${daysAgo} DAY))`
  ).join(',\n') + ';'
);
L.push('');
L.push('-- ---------- 种子数据：旅行笔记 ----------');
L.push('INSERT INTO `travel_note` (`id`,`user_id`,`spot_id`,`title`,`content`,`cover_url`,`images`,`like_count`,`views`,`status`,`created_at`) VALUES');
const NOTE_ROWS = [
  {
    userId: 2,
    spotId: 1,
    title: '漓江竹筏亲测：一日游最优路线',
    content:
      '第一次来桂林，选择了竹江码头出发的漓江精华段。早上8点登船，江面薄雾还未散去，两岸峰林若隐若现，像走进了一幅水墨画。中午抵达阳朔，下午逛西街、租电动车去遇龙河，行程不赶但很充实。tips：①船票提前一天买；②带件薄外套，江风有点凉；③精华段选竹江—兴坪。',
    coverPrompt: '广西桂林漓江竹筏漂流，清晨薄雾中的喀斯特峰林倒映江面，旅行游记封面，风光摄影',
    daysAgo: 2,
    likes: 12,
    views: 320,
  },
  {
    userId: 2,
    spotId: 14,
    title: '涠洲岛三天两夜，海岛慢时光',
    content:
      '从北海国际客运港乘船70分钟登岛。第一天租电动车环岛，火山口地质公园、滴水丹屏、五彩滩挨个打卡；第二天早起看日出，午后在南湾街吃海鲜；第三天睡到自然醒返程。岛上节奏很慢，适合放空。tips：①船票和门票都要提前订；②防晒一定要做足；③看日落推荐滴水丹屏。',
    coverPrompt: '广西北海涠洲岛火山海岸日落，玄武岩礁石与湛蓝海水，海岛旅行游记封面',
    daysAgo: 4,
    likes: 9,
    views: 268,
  },
  {
    userId: 1,
    spotId: 3,
    title: '龙脊梯田灌水期拍摄机位分享',
    content:
      '5-6月是龙脊的灌水期，层层水田像镜子一样铺满山坡，日出时分云海翻涌，随手一拍都是大片。推荐几个机位：①金坑大寨1号观景点的日出；②平安寨七星伴月的晨雾；③索道中途俯拍。提醒：山路弯多，自驾谨慎；山上住宿条件一般，建议轻装。',
    coverPrompt: '广西龙胜龙脊梯田灌水期航拍，层层水田映照天空与云海，云雾缭绕，摄影作品',
    daysAgo: 6,
    likes: 21,
    views: 465,
  },
];
L.push(
  NOTE_ROWS.map((n, i) => {
    const cover = LOCAL_IMG(themeOfSpot(SPOTS[n.spotId - 1]));
    const extra = LOCAL_IMG(`theme-${THEME_KEYS[(n.spotId + 3) % THEME_KEYS.length]}.jpg`);
    const gallery = [cover, extra].join(',');
    return `(${i + 1}, ${n.userId}, ${n.spotId}, ${esc(n.title)}, ${esc(n.content)}, ${esc(cover)}, ${esc(gallery)}, ${n.likes}, ${n.views}, 1, DATE_SUB(NOW(), INTERVAL ${n.daysAgo} DAY))`;
  }).join(',\n') + ';'
);
L.push('');
L.push('-- ---------- 种子数据：评论点赞 ----------');
L.push('INSERT INTO `comment_like` (`id`,`user_id`,`comment_id`,`created_at`) VALUES');
L.push(['(1, 2, 1, DATE_SUB(NOW(), INTERVAL 1 DAY))', '(2, 2, 3, DATE_SUB(NOW(), INTERVAL 4 DAY))', '(3, 2, 5, DATE_SUB(NOW(), INTERVAL 2 DAY))', '(4, 1, 2, DATE_SUB(NOW(), INTERVAL 5 DAY))'].join(',\n') + ';');
L.push('');
L.push('-- ---------- 种子数据：笔记点赞 ----------');
L.push('INSERT INTO `note_like` (`id`,`user_id`,`note_id`,`created_at`) VALUES');
L.push(['(1, 2, 3, DATE_SUB(NOW(), INTERVAL 1 DAY))', '(2, 1, 1, DATE_SUB(NOW(), INTERVAL 2 DAY))', '(3, 1, 3, DATE_SUB(NOW(), INTERVAL 3 DAY))'].join(',\n') + ';');
L.push('');
L.push('-- ---------- 种子数据：门票订单（演示账号） ----------');
L.push('INSERT INTO `ticket_order` (`id`,`user_id`,`spot_id`,`visit_date`,`quantity`,`total_price`,`contact_name`,`contact_phone`,`status`,`remark`,`created_at`) VALUES');
L.push([
  `(1, 2, 1, DATE_ADD(CURDATE(), INTERVAL 5 DAY), 2, 430.00, ${esc('张先生')}, ${esc('13800138000')}, 0, ${esc('竹筏精华段，请安排靠窗座位')}, DATE_SUB(NOW(), INTERVAL 1 DAY))`,
  `(2, 2, 3, DATE_ADD(CURDATE(), INTERVAL 12 DAY), 1, 80.00, ${esc('张先生')}, ${esc('13800138000')}, 0, ${esc('金坑大寨观景台')}, DATE_SUB(NOW(), INTERVAL 2 DAY))`,
  `(3, 2, 14, DATE_SUB(CURDATE(), INTERVAL 7 DAY), 2, 230.00, ${esc('张先生')}, ${esc('13800138000')}, 1, NULL, DATE_SUB(NOW(), INTERVAL 20 DAY))`,
  `(4, 2, 17, DATE_SUB(CURDATE(), INTERVAL 15 DAY), 1, 80.00, ${esc('张先生')}, ${esc('13800138000')}, 1, NULL, DATE_SUB(NOW(), INTERVAL 30 DAY))`,
  `(5, 2, 2, DATE_SUB(CURDATE(), INTERVAL 30 DAY), 1, 55.00, ${esc('张先生')}, ${esc('13800138000')}, 2, ${esc('行程有变，已取消')}, DATE_SUB(NOW(), INTERVAL 35 DAY))`,
].join(',\n') + ';');
L.push('');
L.push('-- ---------- 种子数据：签到记录（演示账号，今日留空便于体验） ----------');
L.push('INSERT INTO `sign_in` (`id`,`user_id`,`sign_date`,`points`,`created_at`) VALUES');
L.push(
  [1, 2, 3, 4, 5]
    .map((daysAgo, i) => `(${i + 1}, 2, DATE_SUB(CURDATE(), INTERVAL ${daysAgo} DAY), 5, DATE_SUB(NOW(), INTERVAL ${daysAgo} DAY))`)
    .join(',\n') + ';'
);
L.push('');
L.push('-- ---------- 种子数据：景区公告 ----------');
L.push('INSERT INTO `notice` (`id`,`title`,`content`,`type`,`level`,`spot_id`,`city_id`,`status`,`publish_at`) VALUES');
const NOTICE_ROWS = [
  ['漓江竹筏分时段预约公告', '为保障游览体验，漓江精华段竹筏自即日起实行分时段预约，请游客提前在本小程序完成门票预约，并按预约时段抵达码头候船。旺季建议提前 1-2 天预订。', 'notice', 2, 1, 3, 1],
  ['国庆假期德天瀑布错峰出行提示', '假期德天跨国瀑布景区客流较大，建议 8:00-10:00 或 15:00 后入园；景区实行单向游览线路，请听从现场工作人员引导。', 'notice', 2, 17, 14, 1],
  ['龙脊梯田灌水期观景平台开放', '5-6 月灌水期，金坑大寨 1 号、2 号观景平台延长开放至 19:00，日出时段增设早班接驳车，具体以景区现场公告为准。', 'notice', 1, 3, 3, 2],
  ['涠洲岛船票实名制提醒', '前往涠洲岛的船票实行实名制，请携带本人身份证件登船；旺季船票紧张，建议与上岛门票一并提前预订。', 'notice', 1, 14, 5, 3],
  ['青秀山夜游活动开启', '青秀山夜游季启动，每周五、周六延长开放至 22:30，龙象塔灯光秀 20:00 开始，夜间入园请留意山路照明与防蚊。', 'activity', 1, 7, 1, 4],
  ['广西文旅消费券发放中', '新一轮广西文旅消费券已上线，可用于部分景区门票与线路产品，数量有限，先到先得，具体使用规则以活动页面为准。', 'activity', 1, null, null, 5],
  ['通灵大峡谷步道维护通告', '因步道维护，通灵大峡谷部分观景段临时封闭，游览线路调整为环线单向通行，预计维护一周，给您带来不便敬请谅解。', 'traffic', 1, 19, 10, 6],
  ['两江四湖夜游航班调整', '受水位影响，两江四湖夜游航班调整为 19:00、20:00 两班，登船口改至日月双塔码头，请已购票游客提前 30 分钟到达。', 'traffic', 1, 5, 3, 7],
];
L.push(
  NOTICE_ROWS.map(
    ([title, content, type, level, spotId, cityId, daysAgo], i) =>
      `(${i + 1}, ${esc(title)}, ${esc(content)}, ${esc(type)}, ${level}, ${spotId == null ? 'NULL' : spotId}, ${cityId == null ? 'NULL' : cityId}, 1, DATE_SUB(NOW(), INTERVAL ${daysAgo} DAY))`
  ).join(',\n') + ';'
);
L.push('');


L.push('SET FOREIGN_KEY_CHECKS = 1;');
L.push('');
L.push('-- 说明：管理员账号 admin / 123456 与演示账号 demo / 123456');
L.push('-- 由后端 com.gx.tour.config.DataInitializer 首次启动时以 BCrypt 加密写入 user 表。');
L.push('');

fs.mkdirSync(path.dirname(OUT), { recursive: true });
fs.writeFileSync(OUT, L.join('\n'), 'utf8');

console.log(`OK  sql/init.sql  cities=${CITIES.length} tags=${TAGS.length} spots=${SPOTS.length} spot_images=${imgRows.length} spot_tags=${tagRows.length} routes=${ROUTES.length} comments=${COMMENT_ROWS.length} checkins=${CHECKIN_ROWS.length} history=${HISTORY_ROWS.length} notes=${NOTE_ROWS.length} orders=5 signins=5 notices=${NOTICE_ROWS.length}`);
console.log(`size = ${(fs.statSync(OUT).size / 1024).toFixed(1)} KB`);

// 供其他脚本（如增量同步景点）复用同一份种子数据
module.exports = { SPOTS, CITIES, TAGS, THEME_BY_TAG, deriveSeasons };
