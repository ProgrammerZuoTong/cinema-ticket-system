// 生成 db/demo.sql（演示数据）。运行：node db/generate-demo.mjs

// 所有日期均以 CURDATE()/NOW() 为基准，保证任何时间导入后都有“今天/未来”的排片与订单。

import fs from 'node:fs';

import path from 'node:path';

import { fileURLToPath } from 'node:url';



const __dirname = path.dirname(fileURLToPath(import.meta.url));

const USER_HASH = '$2a$10$ptlzZf4ozxBkRbonG7KJAeIahlQQjTFx9DTv3W.oepJhx9O4fWXBG'; // 123456

const pad = (n, l = 2) => String(n).padStart(l, '0');

const q = (s) => "'" + String(s).replace(/\\/g, '\\\\').replace(/'/g, "''") + "'";

const rowLabel = (r) => String.fromCharCode(64 + r);

const label = (r, c) => `${rowLabel(r)}排${c}座`;



// ---------- 基准日期（仅用于生成订单号） ----------

const base = new Date();

const ymd = (offset = 0) => {

  const d = new Date(base.getFullYear(), base.getMonth(), base.getDate() + offset);

  return `${d.getFullYear()}${pad(d.getMonth() + 1)}${pad(d.getDate())}`;

};



// 时间 SQL 表达式

function ts(day, time) {

  return `TIMESTAMP(${day === 0 ? 'CURDATE()' : `DATE_ADD(CURDATE(), INTERVAL ${day} DAY)`}, '${time}')`;

}

const addMin = (time, mins) => {

  const [h, m, s] = time.split(':').map(Number);

  let total = h * 60 + m + mins;

  const d = Math.floor(total / 1440);

  total -= d * 1440;

  return { dayAdd: d, time: `${pad(Math.floor(total / 60))}:${pad(total % 60)}:${pad(s || 0)}` };

};



// ---------- 用户 ----------

const users = [

  { id: 2, username: 'user1', nickname: '影迷小王', phone: '13900000001', email: 'user1@test.com', avatar: '/uploads/demo/avatar1.svg' },

  { id: 3, username: 'user2', nickname: '电影爱好者', phone: '13900000002', email: 'user2@test.com', avatar: '/uploads/demo/avatar2.svg' },

  { id: 4, username: 'user3', nickname: '阿杰', phone: '13900000003', email: 'user3@test.com', avatar: '/uploads/demo/avatar3.svg' },

  { id: 5, username: 'user4', nickname: '光影随行', phone: '13900000004', email: 'user4@test.com', avatar: '/uploads/demo/avatar4.svg' },

  { id: 6, username: 'user5', nickname: '星辰大海', phone: '13900000005', email: 'user5@test.com', avatar: '/uploads/demo/avatar5.svg' },

];



// ---------- 电影 ----------

const movies = [

  { id: 1, title: '哪吒之魔童闹海', original: 'Ne Zha 2', director: '饺子', actors: '吕艳婷,囧森瑟夫,瀚墨,陈浩', category: '喜剧,动画', duration: 144, language: '汉语普通话', region: '中国大陆', release: '2025-01-29', score: 8.4, heat: 9900, poster: '/uploads/demo/poster-1.jpg', status: 1,

    desc: '天劫之后，哪吒、敖丙的灵魂虽保住了，但肉身很快会魂飞魄散。太乙真人打算用七色宝莲给二人重塑肉身，却在重塑过程中遭遇重重困难，哪吒、敖丙的命运将走向何方？' },

  { id: 2, title: '欢迎来龙餐馆', original: 'Once Upon a Time in the Middle East', director: '文牧野', actors: '沈腾,蒋奇明,奥马尔·谢里夫,李治廷', category: '剧情,喜剧', duration: 140, language: '汉语普通话', region: '中国大陆', release: '2026-08-11', score: 8.7, heat: 9600, poster: '/uploads/demo/poster-2.jpg', status: 1,

    desc: '徐福为养家还债远赴中东中餐馆当厨师，结识了大堂经理马俊生。两人以地道中国风味把龙餐馆经营得风生水起，战争却突然爆发，他们与餐馆一起被卷入乱世，命运将何去何从？' },

  { id: 3, title: '八仙！', original: 'Eight Immortals', director: '牟正洋', actors: '陈浩,李绍哲,立冬,果子哥哥', category: '喜剧,动画', duration: 144, language: '汉语普通话', region: '中国大陆', release: '2026-07-18', score: 8.2, heat: 8400, poster: '/uploads/demo/poster-3.jpg', status: 1,

    desc: '吕洞宾、钟离权带队，集结何仙姑、铁拐李、韩湘子、曹国舅、蓝采和与张果老，八个身份各异的凡人阴差阳错凑在蓬莱仙境，开起道观过足“神仙”瘾，却意外卷入一场瞒天过海的大事。' },

  { id: 4, title: '流浪地球3', original: 'The Wandering Earth III', director: '郭帆', actors: '吴京,刘德华,杨紫琼,李雪健', category: '科幻,冒险', duration: 173, language: '汉语普通话', region: '中国大陆', release: '2027-02-06', score: 0, heat: 9500, poster: '/uploads/demo/poster-4.jpg', status: 0,

    desc: '太阳即将毁灭，人类在地球表面建造出巨大的推进器，寻找新的家园。宇宙之路危机四伏，为了拯救地球，为了人类能在漫长的 2500 年后抵达新家园，流浪地球时代的年轻人再次挺身而出。' },

  { id: 5, title: '南京照相馆', original: 'Dead to Rights', director: '申奥', actors: '刘昊然,王传君,高叶,王骁', category: '剧情,悬疑', duration: 137, language: '汉语普通话', region: '中国大陆', release: '2025-07-25', score: 8.7, heat: 8800, poster: '/uploads/demo/poster-5.jpg', status: 1,

    desc: '取材于南京大屠杀期间日军真实罪证影像：一群躲在吉祥照相馆避难的百姓，被迫帮日军摄影师冲洗底片，却意外冲印出能证明屠城罪证的照片。面对暴行，他们决定把这些底片留存下去。' },

  { id: 6, title: '镖人：风起大漠', original: 'Blades of the Guardians', director: '袁和平', actors: '吴京,谢霆锋,于适,陈丽君', category: '动作,冒险', duration: 126, language: '汉语普通话', region: '中国大陆', release: '2026-02-17', score: 7.4, heat: 9000, poster: '/uploads/demo/poster-6.jpg', status: 1,

    desc: '大漠之上，镖人、官府、西域五大家族等多方势力盘根错节。“天字第二号逃犯”刀马接下特殊押镖任务，与同伴从西域护镖远赴长安，不料护送对象竟是“天字第一号逃犯”知世郎，抢镖厮杀接连上演。' },

  { id: 7, title: '功夫女足', original: 'Kung Fu Soccer', director: '周星驰', actors: '张小斐,迪丽热巴,张艺兴,刘嘉玲', category: '喜剧,动作', duration: 106, language: '汉语普通话', region: '中国大陆', release: '2026-07-11', score: 5.9, heat: 8600, poster: '/uploads/demo/poster-7.jpg', status: 1,

    desc: '“至尊无敌杯”开赛在即，一众顶尖球队展开前所未有的巅峰对决。功夫女足队员们开局就拿到地狱难度剧本：对手各怀绝技、外界层层施压、赛场诡计一环套一环，她们能否靠功夫在绿茵场上逆风翻盘？' },

  { id: 8, title: '想你了', original: 'A Part of Me', director: '麻赢心', actors: '章若楠,金靖,任彬,李孝谦', category: '剧情', duration: 107, language: '汉语普通话', region: '中国大陆', release: '2026-07-17', score: 6.8, heat: 9300, poster: '/uploads/demo/poster-8.jpg', status: 1,

    desc: '高凡与汪美丽从童年相识到结伴闯荡，一路同行互为后盾，约定做一辈子好朋友。面对人生突如其来的疾病与考验，两人用陪伴和牵挂，把“想你了”变成最坚定的守护。' },

];

const movieById = new Map(movies.map((m) => [m.id, m]));



// ---------- 影院门店（城市 / 行政区 / 商圈 / 地址） ----------
// 说明：id=1 为「光屿中心店」（郑州），是全站默认门店，也是订单/排片/票房演示的数据锚点，请勿改动它的 id。
// tier='core' 的门店配 3 个影厅、完整一周排片；tier='lite' 的门店配 1 个精简影厅、少量排片，以控制数据量。
const venues = [
  // ===== 郑州（中心店 / 大本营）=====
  { id: 1, name: '光屿中心店', cityCode: 'zhengzhou', cityName: '郑州', initial: 'Z', district: '金水区', area: '二七广场',
    address: '二七路 88 号 光屿中心 5F', subway: '地铁 1/3 号线 二七广场站 D 口步行 150 米', phone: '0371-6666 1001',
    hours: '10:00-24:00', tags: 'IMAX 激光,4DX 动感,杜比全景声,免费停车 2 小时,可退改签', sort: 1, tier: 'core' },
  { id: 9, name: '光屿郑东新区店', cityCode: 'zhengzhou', cityName: '郑州', initial: 'Z', district: '郑东新区', area: 'CBD 商务区',
    address: '商务内环路 26 号 光屿国际中心 4F', subway: '地铁 1 号线 会展中心站 B 口', phone: '0371-6666 1009',
    hours: '10:00-23:30', tags: '杜比全景声,巨幕厅,免费停车', sort: 9, tier: 'lite' },
  { id: 10, name: '光屿中原万达店', cityCode: 'zhengzhou', cityName: '郑州', initial: 'Z', district: '中原区', area: '碧沙岗',
    address: '中原中路 168 号 光屿广场 3F', subway: '地铁 5 号线 碧沙岗站 A 口', phone: '0371-6666 1010',
    hours: '10:00-23:30', tags: '4DX 动感,亲子厅,可退改签', sort: 10, tier: 'lite' },
  // ===== 上海（保留原店，新增 1 家补足 3 家）=====
  { id: 2, name: '光屿陆家嘴店', cityCode: 'shanghai', cityName: '上海', initial: 'S', district: '浦东新区', area: '陆家嘴',
    address: '世纪大道 88 号 光屿广场 6F', subway: '地铁 2/4 号线 世纪大道站 1 号口', phone: '021-6888 1002',
    hours: '10:00-23:30', tags: 'IMAX 激光,杜比全景声,江景休息区,可退改签', sort: 2, tier: 'core' },
  { id: 3, name: '光屿徐家汇店', cityCode: 'shanghai', cityName: '上海', initial: 'S', district: '徐汇区', area: '徐家汇',
    address: '虹桥路 168 号 光屿里 5F', subway: '地铁 1/9/11 号线 徐家汇站 12 号口', phone: '021-6888 1003',
    hours: '09:30-24:00', tags: 'CINITY 高帧,杜比全景声,亲子厅,可退改签', sort: 3, tier: 'core' },
  { id: 8, name: '光屿南京西路店', cityCode: 'shanghai', cityName: '上海', initial: 'S', district: '静安区', area: '南京西路',
    address: '南京西路 1266 号 光屿中心 7F', subway: '地铁 2/12/13 号线 南京西路站 6 号口', phone: '021-6888 1008',
    hours: '10:00-24:00', tags: 'IMAX 激光,4DX 动感,杜比全景声,可退改签', sort: 8, tier: 'lite' },
  // ===== 杭州 =====
  { id: 4, name: '光屿西湖店', cityCode: 'hangzhou', cityName: '杭州', initial: 'H', district: '西湖区', area: '湖滨',
    address: '延安路 258 号 光屿湖滨中心 4F', subway: '地铁 1 号线 龙翔桥站 D 口', phone: '0571-8666 2001',
    hours: '10:00-23:30', tags: 'IMAX 激光,4DX 动感,可退改签', sort: 4, tier: 'core' },
  { id: 5, name: '光屿滨江店', cityCode: 'hangzhou', cityName: '杭州', initial: 'H', district: '滨江区', area: '星光大道',
    address: '江南大道 228 号 光屿星光里 3F', subway: '地铁 1 号线 江陵路站 B 口', phone: '0571-8666 2002',
    hours: '10:00-24:00', tags: '杜比全景声,巨幕厅,免费停车 3 小时', sort: 5, tier: 'core' },
  // ===== 苏州 / 南京 =====
  { id: 6, name: '光屿金鸡湖店', cityCode: 'suzhou', cityName: '苏州', initial: 'S', district: '工业园区', area: '金鸡湖',
    address: '苏州大道东 188 号 光屿中心 5F', subway: '地铁 1 号线 星海广场站 3 号口', phone: '0512-6777 3001',
    hours: '10:00-23:30', tags: 'IMAX 激光,杜比全景声,湖景休息区', sort: 6, tier: 'core' },
  { id: 7, name: '光屿新街口店', cityCode: 'nanjing', cityName: '南京', initial: 'N', district: '秦淮区', area: '新街口',
    address: '中山南路 88 号 光屿广场 6F', subway: '地铁 1/2 号线 新街口站 20 号口', phone: '025-8555 4001',
    hours: '10:00-24:00', tags: 'IMAX 激光,4DX 动感,免费停车 2 小时', sort: 7, tier: 'core' },
  // ===== 华北 =====
  { id: 11, name: '光屿国贸店', cityCode: 'beijing', cityName: '北京', initial: 'B', district: '朝阳区', area: '国贸',
    address: '建国门外大街 1 号 光屿中心 6F', subway: '地铁 1/10 号线 国贸站 E 口', phone: '010-6555 1011', hours: '10:00-24:00', tags: 'IMAX 激光,杜比全景声,可退改签', sort: 11, tier: 'lite' },
  { id: 12, name: '光屿西单店', cityCode: 'beijing', cityName: '北京', initial: 'B', district: '西城区', area: '西单',
    address: '西单北大街 131 号 光屿广场 5F', subway: '地铁 1/4 号线 西单站 F 口', phone: '010-6555 1012', hours: '10:00-23:30', tags: '4DX 动感,巨幕厅,可退改签', sort: 12, tier: 'lite' },
  { id: 13, name: '光屿滨江道店', cityCode: 'tianjin', cityName: '天津', initial: 'T', district: '和平区', area: '滨江道',
    address: '滨江道 208 号 光屿中心 4F', subway: '地铁 1/3 号线 营口道站 C 口', phone: '022-2333 1013', hours: '10:00-23:30', tags: '杜比全景声,可退改签', sort: 13, tier: 'lite' },
  { id: 14, name: '光屿中山路店', cityCode: 'shijiazhuang', cityName: '石家庄', initial: 'S', district: '长安区', area: '北国商城',
    address: '中山东路 188 号 光屿广场 5F', subway: '地铁 1 号线 北国商城站 B 口', phone: '0311-8666 1014', hours: '10:00-23:00', tags: 'IMAX 激光,可退改签', sort: 14, tier: 'lite' },
  { id: 15, name: '光屿柳巷店', cityCode: 'taiyuan', cityName: '太原', initial: 'T', district: '迎泽区', area: '柳巷',
    address: '柳巷南路 66 号 光屿中心 4F', subway: '地铁 2 号线 柳巷站 A 口', phone: '0351-4666 1015', hours: '10:00-23:00', tags: '杜比全景声,可退改签', sort: 15, tier: 'lite' },
  // ===== 东北 =====
  { id: 16, name: '光屿中街店', cityCode: 'shenyang', cityName: '沈阳', initial: 'S', district: '沈河区', area: '中街',
    address: '中街路 168 号 光屿广场 6F', subway: '地铁 1 号线 中街站 C 口', phone: '024-2333 1016', hours: '10:00-23:00', tags: 'IMAX 激光,可退改签', sort: 16, tier: 'lite' },
  { id: 17, name: '光屿中山广场店', cityCode: 'dalian', cityName: '大连', initial: 'D', district: '中山区', area: '中山广场',
    address: '中山路 9 号 光屿中心 5F', subway: '地铁 2 号线 中山广场站 D 口', phone: '0411-8366 1017', hours: '10:00-23:00', tags: '杜比全景声,可退改签', sort: 17, tier: 'lite' },
  { id: 18, name: '光屿重庆路店', cityCode: 'changchun', cityName: '长春', initial: 'C', district: '朝阳区', area: '重庆路',
    address: '重庆路 618 号 光屿广场 5F', subway: '地铁 1 号线 解放大路站 B 口', phone: '0431-8566 1018', hours: '10:00-23:00', tags: '4DX 动感,可退改签', sort: 18, tier: 'lite' },
  { id: 19, name: '光屿中央大街店', cityCode: 'harbin', cityName: '哈尔滨', initial: 'H', district: '道里区', area: '中央大街',
    address: '中央大街 128 号 光屿中心 4F', subway: '地铁 2 号线 中央大街站 A 口', phone: '0451-8466 1019', hours: '10:00-23:00', tags: '杜比全景声,可退改签', sort: 19, tier: 'lite' },
  // ===== 华中 =====
  { id: 20, name: '光屿光谷店', cityCode: 'wuhan', cityName: '武汉', initial: 'W', district: '洪山区', area: '光谷广场',
    address: '珞喻路 889 号 光屿广场 6F', subway: '地铁 2 号线 光谷广场站 C 口', phone: '027-8766 1020', hours: '10:00-24:00', tags: 'IMAX 激光,4DX 动感,可退改签', sort: 20, tier: 'lite' },
  { id: 21, name: '光屿五一广场店', cityCode: 'changsha', cityName: '长沙', initial: 'C', district: '芙蓉区', area: '五一广场',
    address: '五一大道 168 号 光屿中心 5F', subway: '地铁 1/2 号线 五一广场站 8 口', phone: '0731-8466 1021', hours: '10:00-24:00', tags: '杜比全景声,可退改签', sort: 21, tier: 'lite' },
  { id: 22, name: '光屿八一广场店', cityCode: 'nanchang', cityName: '南昌', initial: 'N', district: '东湖区', area: '八一广场',
    address: '八一大道 266 号 光屿广场 5F', subway: '地铁 1/2 号线 八一广场站 D 口', phone: '0791-8666 1022', hours: '10:00-23:30', tags: 'IMAX 激光,可退改签', sort: 22, tier: 'lite' },
  // ===== 华南 =====
  { id: 23, name: '光屿天河城店', cityCode: 'guangzhou', cityName: '广州', initial: 'G', district: '天河区', area: '天河城',
    address: '天河路 208 号 光屿中心 7F', subway: '地铁 1/3 号线 体育西路站 E 口', phone: '020-8555 1023', hours: '10:00-24:00', tags: 'IMAX 激光,杜比全景声,可退改签', sort: 23, tier: 'lite' },
  { id: 24, name: '光屿珠江新城店', cityCode: 'guangzhou', cityName: '广州', initial: 'G', district: '天河区', area: '珠江新城',
    address: '华夏路 10 号 光屿广场 4F', subway: '地铁 3/5 号线 珠江新城站 B 口', phone: '020-8555 1024', hours: '10:00-24:00', tags: '4DX 动感,江景休息区,可退改签', sort: 24, tier: 'lite' },
  { id: 25, name: '光屿福田店', cityCode: 'shenzhen', cityName: '深圳', initial: 'S', district: '福田区', area: '华强北',
    address: '华强北路 1009 号 光屿中心 6F', subway: '地铁 2/3 号线 华强北站 A 口', phone: '0755-8333 1025', hours: '10:00-24:00', tags: 'IMAX 激光,杜比全景声,可退改签', sort: 25, tier: 'lite' },
  { id: 26, name: '光屿南山科技园店', cityCode: 'shenzhen', cityName: '深圳', initial: 'S', district: '南山区', area: '科技园',
    address: '科苑南路 88 号 光屿广场 5F', subway: '地铁 1 号线 深大站 C 口', phone: '0755-8333 1026', hours: '10:00-24:00', tags: '4DX 动感,巨幕厅,可退改签', sort: 26, tier: 'lite' },
  { id: 27, name: '光屿骑楼老街店', cityCode: 'haikou', cityName: '海口', initial: 'H', district: '龙华区', area: '骑楼老街',
    address: '中山路 28 号 光屿中心 4F', subway: '公交  rider 骑楼老街站', phone: '0898-6666 1027', hours: '10:00-23:00', tags: '杜比全景声,可退改签', sort: 27, tier: 'lite' },
  { id: 28, name: '光屿朝阳广场店', cityCode: 'nanning', cityName: '南宁', initial: 'N', district: '兴宁区', area: '朝阳广场',
    address: '朝阳路 66 号 光屿广场 5F', subway: '地铁 1/2 号线 朝阳广场站 D 口', phone: '0771-2333 1028', hours: '10:00-23:30', tags: 'IMAX 激光,可退改签', sort: 28, tier: 'lite' },
  // ===== 西南 =====
  { id: 29, name: '光屿春熙路店', cityCode: 'chengdu', cityName: '成都', initial: 'C', district: '锦江区', area: '春熙路',
    address: '中纱帽街 8 号 光屿中心 6F', subway: '地铁 2/3 号线 春熙路站 E 口', phone: '028-8666 1029', hours: '10:00-24:00', tags: 'IMAX 激光,4DX 动感,可退改签', sort: 29, tier: 'lite' },
  { id: 30, name: '光屿解放碑店', cityCode: 'chongqing', cityName: '重庆', initial: 'C', district: '渝中区', area: '解放碑',
    address: '解放碑步行街 88 号 光屿广场 7F', subway: '地铁 2 号线 临江门站 A 口', phone: '023-6333 1030', hours: '10:00-24:00', tags: '杜比全景声,巨幕厅,可退改签', sort: 30, tier: 'lite' },
  { id: 31, name: '光屿南屏街店', cityCode: 'kunming', cityName: '昆明', initial: 'K', district: '五华区', area: '南屏街',
    address: '南屏街 88 号 光屿中心 5F', subway: '地铁 1/2 号线 东风广场站 B 口', phone: '0871-6333 1031', hours: '10:00-23:30', tags: 'IMAX 激光,可退改签', sort: 31, tier: 'lite' },
  { id: 32, name: '光屿甲秀楼店', cityCode: 'guiyang', cityName: '贵阳', initial: 'G', district: '南明区', area: '甲秀楼',
    address: '南华路 18 号 光屿广场 4F', subway: '地铁 1 号线 河滨公园站 C 口', phone: '0851-8555 1032', hours: '10:00-23:00', tags: '杜比全景声,可退改签', sort: 32, tier: 'lite' },
  // ===== 西北 =====
  { id: 33, name: '光屿钟楼店', cityCode: 'xian', cityName: '西安', initial: 'X', district: '碑林区', area: '钟楼',
    address: '南大街 66 号 光屿中心 6F', subway: '地铁 2 号线 钟楼站 B 口', phone: '029-8666 1033', hours: '10:00-24:00', tags: 'IMAX 激光,4DX 动感,可退改签', sort: 33, tier: 'lite' },
  { id: 34, name: '光屿张掖路店', cityCode: 'lanzhou', cityName: '兰州', initial: 'L', district: '城关区', area: '张掖路',
    address: '张掖路 128 号 光屿广场 5F', subway: '地铁 1 号线 西关站 A 口', phone: '0931-8444 1034', hours: '10:00-23:00', tags: '杜比全景声,可退改签', sort: 34, tier: 'lite' },
  // ===== 华东（续）=====
  { id: 35, name: '光屿泉城广场店', cityCode: 'jinan', cityName: '济南', initial: 'J', district: '历下区', area: '泉城广场',
    address: '泉城路 188 号 光屿中心 5F', subway: '地铁 2 号线 泉城路站 D 口', phone: '0531-6666 1035', hours: '10:00-23:30', tags: 'IMAX 激光,可退改签', sort: 35, tier: 'lite' },
  { id: 36, name: '光屿五四广场店', cityCode: 'qingdao', cityName: '青岛', initial: 'Q', district: '市南区', area: '五四广场',
    address: '香港中路 36 号 光屿广场 6F', subway: '地铁 2/3 号线 五四广场站 E 口', phone: '0532-6666 1036', hours: '10:00-23:30', tags: '杜比全景声,海景休息区,可退改签', sort: 36, tier: 'lite' },
  { id: 37, name: '光屿天一广场店', cityCode: 'ningbo', cityName: '宁波', initial: 'N', district: '海曙区', area: '天一广场',
    address: '中山东路 188 号 光屿中心 5F', subway: '地铁 1/2 号线 鼓楼站 B 口', phone: '0574-8666 1037', hours: '10:00-23:30', tags: 'IMAX 激光,可退改签', sort: 37, tier: 'lite' },
  { id: 38, name: '光屿三坊七巷店', cityCode: 'fuzhou', cityName: '福州', initial: 'F', district: '鼓楼区', area: '三坊七巷',
    address: '八一七北路 88 号 光屿广场 4F', subway: '地铁 1 号线 东街口站 C 口', phone: '0591-8333 1038', hours: '10:00-23:00', tags: '杜比全景声,可退改签', sort: 38, tier: 'lite' },
  { id: 39, name: '光屿中山路店', cityCode: 'xiamen', cityName: '厦门', initial: 'X', district: '思明区', area: '中山路',
    address: '中山路 68 号 光屿中心 5F', subway: '地铁 1 号线 镇海路站 2 口', phone: '0592-2333 1039', hours: '10:00-23:30', tags: 'IMAX 激光,可退改签', sort: 39, tier: 'lite' },
  { id: 40, name: '光屿淮河路店', cityCode: 'hefei', cityName: '合肥', initial: 'H', district: '庐阳区', area: '淮河路',
    address: '淮河路 266 号 光屿广场 5F', subway: '地铁 1/2 号线 大东门站 A 口', phone: '0551-6333 1040', hours: '10:00-23:30', tags: '杜比全景声,可退改签', sort: 40, tier: 'lite' },
  { id: 41, name: '光屿崇安寺店', cityCode: 'wuxi', cityName: '无锡', initial: 'W', district: '梁溪区', area: '崇安寺',
    address: '中山路 88 号 光屿中心 5F', subway: '地铁 1/2 号线 三阳广场站 9 口', phone: '0510-8333 1041', hours: '10:00-23:30', tags: 'IMAX 激光,可退改签', sort: 41, tier: 'lite' },
  { id: 42, name: '光屿五马街店', cityCode: 'wenzhou', cityName: '温州', initial: 'W', district: '鹿城区', area: '五马街',
    address: '五马街 128 号 光屿广场 4F', subway: '公交 五马街站', phone: '0577-8666 1042', hours: '10:00-23:00', tags: '杜比全景声,可退改签', sort: 42, tier: 'lite' },
  { id: 43, name: '光屿祖庙店', cityCode: 'foshan', cityName: '佛山', initial: 'F', district: '禅城区', area: '祖庙',
    address: '祖庙路 66 号 光屿中心 5F', subway: '广佛线 祖庙站 B 口', phone: '0757-8333 1043', hours: '10:00-23:30', tags: 'IMAX 激光,可退改签', sort: 43, tier: 'lite' },
  { id: 44, name: '光屿hongfan店', cityCode: 'dongguan', cityName: '东莞', initial: 'D', district: '东城区', area: '鸿福路',
    address: '鸿福路 88 号 光屿广场 6F', subway: '地铁 2 号线 鸿福路站 C 口', phone: '0769-2333 1044', hours: '10:00-23:30', tags: '杜比全景声,可退改签', sort: 44, tier: 'lite' },
];

// ---------- 影厅与座位模板 ----------
// core 门店：3 个影厅，沿用 id=(venueId-1)*3+no 规则（保证 id=1 的排片/订单数据锚点不变）
// lite 门店：1 个精简影厅，id 从 1000 起分配，避免与 core 规则冲突
const HALL_LAYOUT = [
  { no: 1, name: '1号厅', type: 'IMAX', rows: 8, cols: 10 },
  { no: 2, name: '2号厅', type: '4DX', rows: 8, cols: 10 },
  { no: 3, name: '3号厅', type: '普通厅', rows: 8, cols: 12 },
];
const LITE_HALL_LAYOUT = [
  { no: 1, name: '1号厅', type: 'IMAX', rows: 6, cols: 10 },
];
const halls = [];
let liteHallId = 1000;
// 先给 core 建厅（保持老 id 规则），再给 lite 建厅
for (const v of venues) {
  if (v.tier === 'core') {
    for (const h of HALL_LAYOUT) {
      halls.push({ id: (v.id - 1) * 3 + h.no, venueId: v.id, name: h.name, type: h.type, rows: h.rows, cols: h.cols });
    }
  }
}
for (const v of venues) {
  if (v.tier === 'lite') {
    for (const h of LITE_HALL_LAYOUT) {
      halls.push({ id: liteHallId++, venueId: v.id, name: h.name, type: h.type, rows: h.rows, cols: h.cols });
    }
  }
}
const hallsByVenue = new Map();
for (const h of halls) {
  if (!hallsByVenue.has(h.venueId)) hallsByVenue.set(h.venueId, []);
  hallsByVenue.get(h.venueId).push(h);
}
function seatTypeOf(hallId, r, c) {
  const hall = halls.find((h) => h.id === hallId);
  if (hall && hall.type === 'IMAX') {
    if (r === 2 && c >= 4 && c <= 7) return 3; // VIP
    if (r >= 3 && (c === 5 || c === 6)) return 2; // 情侣
    return 1;
  }
  if (hall && hall.type === '4DX') {
    if (r === 2 && c >= 4 && c <= 7) return 3;
    return 1;
  }
  return 1;
}
const hallSeats = {};

for (const h of halls) {

  hallSeats[h.id] = [];

  for (let r = 1; r <= h.rows; r++) for (let c = 1; c <= h.cols; c++) hallSeats[h.id].push({ row: r, col: c, type: seatTypeOf(h.id, r, c) });

}



// ---------- 排片 ----------

const scheduleDefs = [

  // [movieId, hallId, dayOffset, 'HH:MM', version, price, status]

  // 过去场次（供“已完成”订单与评价使用）

  [6, 2, -5, '14:00', '4DX', 55, 1],

  [6, 1, -4, '19:30', 'IMAX', 55, 1],

  [2, 3, -3, '14:00', '普通', 45, 1],

  [1, 1, -3, '19:00', 'IMAX', 50, 1],

  [2, 3, -2, '14:00', '普通', 45, 1],

  [3, 2, -1, '15:00', '普通', 45, 1],

  [8, 1, -1, '19:00', 'IMAX', 55, 1],

  [2, 2, -2, '20:00', '普通', 45, 1],

  // 今天

  [1, 1, 0, '10:00', 'IMAX', 50, 1],

  [6, 2, 0, '13:30', '4DX', 55, 1],

  [2, 3, 0, '14:00', '普通', 45, 1],

  [3, 3, 0, '15:00', '普通', 50, 1],

  [1, 1, 0, '16:00', 'IMAX', 50, 1],

  [8, 2, 0, '18:00', '3D', 55, 1],

  [2, 2, 0, '19:00', '普通', 45, 1],

  [7, 1, 0, '20:00', 'IMAX', 55, 1],

  // 未来 6 天

  [5, 2, 1, '10:30', '普通', 40, 1],

  [2, 3, 1, '13:00', '普通', 45, 1],

  [1, 1, 1, '14:30', 'IMAX', 50, 1],

  [3, 2, 1, '16:00', '普通', 45, 1],

  [6, 1, 1, '19:30', 'IMAX', 55, 1],

  [2, 3, 2, '14:00', '普通', 45, 1],

  [8, 2, 2, '18:00', '3D', 55, 1],

  [5, 3, 2, '19:00', '普通', 40, 1],

  [2, 3, 3, '13:00', '普通', 45, 1],

  [1, 1, 3, '15:00', 'IMAX', 50, 1],

  [6, 2, 3, '18:30', '4DX', 55, 0], // 演示“已取消”状态

  [3, 1, 3, '20:00', '普通', 45, 1],

  [2, 3, 4, '14:00', '普通', 45, 1],

  [8, 2, 4, '19:00', '3D', 55, 1],

  [2, 3, 5, '14:00', '普通', 45, 1],

  [2, 3, 6, '14:00', '普通', 45, 1],

];

const schedules = scheduleDefs.map((d, i) => {
  const [movieId, hallId, day, time, version, price, status] = d;
  const m = movieById.get(movieId);
  const end = addMin(time + ':00', m.duration + 15);
  return { id: i + 1, movieId, hallId, day, time: time + ':00', endDay: day + end.dayAdd, endTime: end.time, version, price, status };
});

// ---------- 其他门店排片（未来 7 天，每天 4 场；不影响中心店的订单与票房演示） ----------
const moviePrice = { 1: 50, 2: 45, 3: 48, 5: 42, 6: 45, 7: 40, 8: 42 };
const venueAdd = { 2: 6, 3: 4, 4: 2, 5: 4, 6: 0, 7: 2 };
const showPool = [1, 2, 3, 5, 6, 7, 8];
const showSlots = [
  { time: '10:30', hallNo: 1, version: 'IMAX' },
  { time: '13:20', hallNo: 2, version: '4DX' },
  { time: '16:00', hallNo: 3, version: '普通' },
  { time: '21:50', hallNo: 1, version: 'IMAX' },
];
// lite 门店只排 2 场/天（控制数据量），core 门店沿用 4 场/天
const LITE_SHOW_SLOTS = [
  { time: '13:30', hallNo: 1, version: 'IMAX' },
  { time: '19:30', hallNo: 1, version: 'IMAX' },
];
let nextSchedId = schedules.length + 1;
for (const v of venues) {
  if (v.id === 1) continue; // 中心店用固定排片 scheduleDefs
  const vh = hallsByVenue.get(v.id) || [];
  if (!vh.length) continue;
  const isLite = v.tier === 'lite';
  const slots = isLite ? LITE_SHOW_SLOTS : showSlots;
  for (let day = 0; day <= 6; day++) {
    slots.forEach((slot, idx) => {
      const movieId = showPool[(v.id * 2 + day * 3 + idx * 2) % showPool.length];
      const m = movieById.get(movieId);
      const hall = isLite ? vh[0] : vh.find((h) => h.name === slot.hallNo + '号厅') || vh[slot.hallNo - 1];
      const hallId = hall.id;
      const end = addMin(slot.time + ':00', m.duration + 15);
      const price = moviePrice[movieId] + (venueAdd[v.id] || 0) + (slot.hallNo >= 3 ? 0 : 10);
      schedules.push({
        id: nextSchedId++,
        movieId,
        hallId,
        day,
        time: slot.time + ':00',
        endDay: day + end.dayAdd,
        endTime: end.time,
        version: slot.version,
        price,
        status: 1,
        venueId: v.id,
      });
    });
  }
}
const schedById = new Map(schedules.map((s) => [s.id, s]));

const hallsById = new Map(halls.map((h) => [h.id, h]));



// 场次座位

const schedSeats = new Map();

let seatIdSeq = 0;

const allSchedSeats = [];

for (const s of schedules) {

  const h = halls.find((x) => x.id === s.hallId);

  const map = new Map();

  for (const st of hallSeats[s.hallId]) {

    const obj = { id: ++seatIdSeq, scheduleId: s.id, row: st.row, col: st.col, type: st.type, status: 0, orderId: null };

    map.set(`${st.row}-${st.col}`, obj);

    allSchedSeats.push(obj);

  }

  schedSeats.set(s.id, { map, rows: h.rows, cols: h.cols });

}



// ---------- 订单构建 ----------

const orders = [];

let orderSeq = 0;

function makeOrderNo(dayOffset, time) {

  orderSeq++;

  const d = `${ymd(dayOffset)}${time.replace(/:/g, '')}`;

  return `${d}${pad(2800 + orderSeq, 7)}`;

}

function slotsOf(sid, n, explicit, seedRow) {

  const { map, rows, cols } = schedSeats.get(sid);

  const chosen = [];

  if (explicit) {

    for (const [r, c] of explicit) {

      const s = map.get(`${r}-${c}`);

      if (!s || s.type === 0 || s.status !== 0) throw new Error(`座位不可用 schedule=${sid} ${r}-${c}`);

      chosen.push(s);

    }

    if (chosen.length !== n) throw new Error('座位数不匹配');

    return chosen;

  }

  const startRow = ((seedRow || 0) % rows) + 1;

  outer: for (let k = 0; k < rows; k++) {

    const r = ((startRow - 1 + k) % rows) + 1;

    for (let c = 1; c <= cols - n + 1; c++) {

      let ok = true;

      for (let t = 0; t < n; t++) {

        const s = map.get(`${r}-${c + t}`);

        if (!s || s.type === 0 || s.status !== 0) { ok = false; break; }

      }

      if (ok) {

        for (let t = 0; t < n; t++) chosen.push(map.get(`${r}-${c + t}`));

        break outer;

      }

    }

  }

  if (chosen.length !== n) {

    for (const s of map.values()) {

      if (chosen.length >= n) break;

      if (s.type !== 0 && s.status === 0) chosen.push(s);

    }

  }

  if (chosen.length !== n) throw new Error(`场次 ${sid} 座位不足`);

  return chosen;

}

/**

 * @param opts {user, schedId, n, status, payMethod, createDay, createTime, payDay, payTime, refundDay, refundTime, explicit, seedRow, pending, comment}

 */

function addOrder(opts) {

  const s = schedById.get(opts.schedId);

  const seats = slotsOf(opts.schedId, opts.n, opts.explicit, opts.seedRow ?? (orders.length + 1));

  // 占用/释放座位

  for (const st of seats) {

    if (opts.status === 0) st.status = 1;

    else if (opts.status === 1 || opts.status === 3) st.status = 2;

    // 已退票(2)/已取消(4) 座位保持可售

  }

  const ticketCount = seats.length;

  const total = ticketCount * s.price;

  const sorted = [...seats].sort((a, b) => a.row - b.row || a.col - b.col);

  // 订单号：待支付演示单使用下单时刻作为时间片段，避免出现 000000

  const orderNoTime = opts.pending ? '17:30:00' : opts.createTime;

  const order = {

    id: orders.length + 1,

    ...opts,

    seats: sorted.map((x) => ({ row: x.row, col: x.col, seatId: x.id, label: label(x.row, x.col) })),

    ticketCount,

    total,

    orderNo: makeOrderNo(opts.createDay, orderNoTime),

  };

  orders.push(order);

  return order;

}



// A. 演示账号 user1（影迷小王）的已完成订单（4 条已评价 + 1 条待评价）

addOrder({ user: 2, schedId: 1, n: 2, status: 3, payMethod: 'ALIPAY', createDay: -6, createTime: '19:18:22', payDay: -6, payTime: '19:18:50', explicit: [[2, 3], [2, 4]],

  comment: { day: -5, time: '18:20:11', rating: 10, content: '很好' } });

addOrder({ user: 2, schedId: 3, n: 2, status: 3, payMethod: 'WECHAT', createDay: -4, createTime: '20:10:05', payDay: -4, payTime: '20:10:33', explicit: [[3, 6], [3, 7]],

  comment: { day: -3, time: '22:05:40', rating: 10, content: '很好' } });

addOrder({ user: 2, schedId: 4, n: 1, status: 3, payMethod: 'ALIPAY', createDay: -4, createTime: '10:03:18', payDay: -4, payTime: '10:03:52', explicit: [[4, 8]],

  comment: { day: -4, time: '12:10:05', rating: 9, content: '哪吒太燃了，敖丙和哪吒的兄弟情又燃又感动！' } });

addOrder({ user: 2, schedId: 6, n: 2, status: 3, payMethod: 'WECHAT', createDay: -2, createTime: '21:00:12', payDay: -2, payTime: '21:00:44', explicit: [[3, 5], [3, 6]],

  comment: { day: -2, time: '23:00:18', rating: 9, content: '八仙的脑洞太绝了，从头笑到尾，蓬莱草台班子太上头！' } });

addOrder({ user: 2, schedId: 7, n: 2, status: 3, payMethod: 'ALIPAY', createDay: -1, createTime: '12:28:40', payDay: -1, payTime: '12:29:02', explicit: [[6, 6], [6, 7]] }); // 已完成待评价



// B. 其他用户的已完成订单 + 评价

addOrder({ user: 4, schedId: 5, n: 2, status: 3, payMethod: 'WECHAT', createDay: -3, createTime: '17:58:10', payDay: -3, payTime: '17:58:41', explicit: [[4, 5], [4, 6]],

  comment: { day: -2, time: '17:05:20', rating: 8.5, content: '沈腾和蒋奇明搭档太有化学反应了，笑着笑着就哭了。' } });

addOrder({ user: 3, schedId: 4, n: 2, status: 3, payMethod: 'ALIPAY', createDay: -5, createTime: '09:08:11', payDay: -5, payTime: '09:08:40', explicit: [[5, 8], [5, 9]],

  comment: { day: -3, time: '20:15:10', rating: 9.0, content: '带全家来看的，孩子看得特别开心，特效和画面都太震撼了！' } });

addOrder({ user: 5, schedId: 2, n: 3, status: 3, payMethod: 'WECHAT', createDay: -4, createTime: '11:58:20', payDay: -4, payTime: '11:58:55', explicit: [[6, 5], [6, 6], [6, 7]],

  comment: { day: -4, time: '22:30:15', rating: 9.5, content: '大漠风沙的打戏太爽了，马背上的对决看得手心全是汗。' } });

addOrder({ user: 6, schedId: 6, n: 2, status: 3, payMethod: 'ALIPAY', createDay: -2, createTime: '09:38:10', payDay: -2, payTime: '09:38:44', explicit: [[4, 7], [4, 8]],

  comment: { day: -1, time: '18:02:40', rating: 8.5, content: '轻松解压又有燃点，八仙凑团的设定太好笑了。' } });

addOrder({ user: 3, schedId: 3, n: 2, status: 3, payMethod: 'WECHAT', createDay: -5, createTime: '21:12:00', payDay: -5, payTime: '21:12:30', explicit: [[5, 8], [5, 9]],

  comment: { day: -3, time: '18:20:30', rating: 9.5, content: '战火里的烟火气最动人，大银幕看后劲很大。' } });

addOrder({ user: 5, schedId: 7, n: 2, status: 3, payMethod: 'ALIPAY', createDay: -2, createTime: '10:58:21', payDay: -2, payTime: '10:58:50', explicit: [[7, 6], [7, 7]],

  comment: { day: -1, time: '22:40:00', rating: 8.5, content: '两个女孩相互陪伴的细节太戳了，看完想给好朋友发消息。' } });

addOrder({ user: 6, schedId: 4, n: 2, status: 3, payMethod: 'WECHAT', createDay: -4, createTime: '20:28:11', payDay: -4, payTime: '20:28:40', explicit: [[6, 8], [6, 9]],

  comment: { day: -3, time: '21:35:00', rating: 8.5, content: '我命由我不由天，哪吒的成长线依然热血又催泪。' } });

addOrder({ user: 4, schedId: 2, n: 2, status: 3, payMethod: 'ALIPAY', createDay: -5, createTime: '13:08:11', payDay: -5, payTime: '13:08:40', explicit: [[7, 8], [7, 9]],

  comment: { day: -4, time: '22:10:00', rating: 9.0, content: '刀马的江湖气拉满，镖局众人的群像戏太帅了。' } });

addOrder({ user: 4, schedId: 6, n: 2, status: 3, payMethod: 'WECHAT', createDay: -2, createTime: '10:18:20', payDay: -2, payTime: '10:18:50', explicit: [[4, 9], [4, 10]],

  comment: { day: -1, time: '18:30:00', rating: 9.5, content: '每个神仙都又菜又可爱，合家欢首选。' } });



// C. 今日 8 笔已支付订单（合计 805.00 元）

const todayPaid = [

  { user: 3, schedId: 10, n: 2, amount: 110, pay: '09:12:10', payT: '09:12:38', method: 'ALIPAY', seed: 2 },

  { user: 5, schedId: 13, n: 2, amount: 100, pay: '10:05:22', payT: '10:05:50', method: 'WECHAT', seed: 1 },

  { user: 6, schedId: 15, n: 3, amount: 135, pay: '10:42:08', payT: '10:42:36', method: 'ALIPAY', seed: 3 },

  { user: 4, schedId: 16, n: 3, amount: 165, pay: '11:20:15', payT: '11:20:47', method: 'WECHAT', seed: 2 },

  { user: 2, schedId: 9, n: 2, amount: 100, pay: '08:46:12', payT: '08:46:40', method: 'ALIPAY', seed: 3 },

  { user: 4, schedId: 11, n: 2, amount: 90, pay: '12:01:05', payT: '12:01:33', method: 'WECHAT', seed: 4 },

  { user: 5, schedId: 14, n: 1, amount: 55, pay: '13:15:30', payT: '13:15:58', method: 'ALIPAY', seed: 4 },

  { user: 3, schedId: 12, n: 1, amount: 50, pay: '13:40:18', payT: '13:40:45', method: 'WECHAT', seed: 5 },

];

for (const t of todayPaid) {

  addOrder({ user: t.user, schedId: t.schedId, n: t.n, status: 1, payMethod: t.method, createDay: 0, createTime: t.pay, payDay: 0, payTime: t.payT, seedRow: t.seed });

}



// D. 今日 1 笔待支付订单（15 分钟倒计时，锁定座位）

addOrder({ user: 2, schedId: 15, n: 2, status: 0, createDay: 0, createTime: '00:00:00', pending: true, explicit: [[5, 8], [5, 9]] });



// E. 已支付（提前购买未来场次，近 5 天下单）

const futurePaid = [

  { user: 3, schedId: 18, n: 2, cd: -1, ct: '15:10:20', pt: '15:11:02' },

  { user: 4, schedId: 19, n: 2, cd: -1, ct: '16:00:11', pt: '16:00:41' },

  { user: 5, schedId: 21, n: 2, cd: -2, ct: '10:00:10', pt: '10:00:43' },

  { user: 2, schedId: 22, n: 2, cd: -2, ct: '20:30:15', pt: '20:30:48' },

  { user: 6, schedId: 23, n: 2, cd: -2, ct: '21:00:05', pt: '21:00:39' },

  { user: 4, schedId: 26, n: 2, cd: -3, ct: '09:30:11', pt: '09:30:44' },

  { user: 3, schedId: 29, n: 1, cd: -3, ct: '12:00:20', pt: '12:00:50' },

  { user: 5, schedId: 30, n: 2, cd: -4, ct: '14:00:15', pt: '14:00:45' },

  { user: 6, schedId: 31, n: 2, cd: -4, ct: '18:00:10', pt: '18:00:40' },

  { user: 3, schedId: 32, n: 2, cd: -5, ct: '11:00:10', pt: '11:00:39' },

];

for (const f of futurePaid) addOrder({ user: f.user, schedId: f.schedId, n: f.n, status: 1, payMethod: orderSeqKey(orderSeq) ? 'ALIPAY' : 'WECHAT', createDay: f.cd, createTime: f.ct, payDay: f.cd, payTime: f.pt });

function orderSeqKey(n) { return n % 2 === 0; }



// F. 已退票订单（10 笔）

const refunded = [

  { user: 3, schedId: 10, n: 2, cd: -2, ct: '11:00:10', pt: '11:00:40', rd: -1, rt: '18:00:10' },

  { user: 4, schedId: 15, n: 1, cd: -1, ct: '10:10:10', pt: '10:10:40', rd: -1, rt: '19:20:00' },

  { user: 5, schedId: 18, n: 2, cd: -1, ct: '09:20:10', pt: '09:20:40', rd: 0, rt: '08:30:00' },

  { user: 6, schedId: 21, n: 2, cd: -1, ct: '12:10:10', pt: '12:10:40', rd: -1, rt: '20:05:00' },

  { user: 3, schedId: 24, n: 2, cd: -2, ct: '13:15:10', pt: '13:15:40', rd: -1, rt: '14:20:00' },

  { user: 2, schedId: 25, n: 1, cd: -2, ct: '17:00:10', pt: '17:00:40', rd: -1, rt: '21:30:00' },

  { user: 4, schedId: 28, n: 2, cd: -3, ct: '10:00:10', pt: '10:00:40', rd: -2, rt: '09:30:00' },

  { user: 5, schedId: 30, n: 1, cd: -4, ct: '15:00:10', pt: '15:00:40', rd: -3, rt: '10:15:00' },

  { user: 6, schedId: 19, n: 1, cd: -1, ct: '18:30:10', pt: '18:30:40', rd: -1, rt: '22:10:00' },

  { user: 3, schedId: 26, n: 2, cd: -3, ct: '14:20:10', pt: '14:20:40', rd: -2, rt: '16:45:00' },

];

for (const r of refunded) addOrder({ user: r.user, schedId: r.schedId, n: r.n, status: 2, payMethod: 'ALIPAY', createDay: r.cd, createTime: r.ct, payDay: r.cd, payTime: r.pt, refundDay: r.rd, refundTime: r.rt });



// G. 已取消（超时未支付）订单 27 笔

const randSeeded = (() => { let s = 20260819; return () => { s = (s * 9301 + 49297) % 233280; return s / 233280; }; })();

const cancelPool = [9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 28, 29, 30, 31, 32, 1, 2, 3, 4, 5, 6, 7, 8];

for (let i = 0; i < 27; i++) {

  const day = -(1 + Math.floor(randSeeded() * 14));

  const hh = 8 + Math.floor(randSeeded() * 14);

  const mm = Math.floor(randSeeded() * 60);

  const t = `${pad(hh)}:${pad(mm)}:${pad(Math.floor(randSeeded() * 60))}`;

  const sid = cancelPool[i % cancelPool.length];

  addOrder({ user: 3 + (i % 4), schedId: sid, n: 1 + (i % 3), status: 4, createDay: day, createTime: t, seedRow: i + 2 });

}



// H. 其余“已完成”订单：最近 6 天补足票房趋势（共 13 笔）

const recentExtra = [

  // day -6 共 370

  { user: 3, sid: 1, n: 3, d: -6, t: '10:05:10' }, { user: 4, sid: 1, n: 2, d: -6, t: '11:20:10' }, { user: 5, sid: 4, n: 1, d: -6, t: '14:00:10' }, { user: 6, sid: 3, n: 1, d: -6, t: '16:30:10' },

  // day -5 共 135

  { user: 4, sid: 2, n: 3, d: -5, t: '20:00:10' },

  // day -3 共 410

  { user: 3, sid: 2, n: 3, d: -3, t: '09:10:10' }, { user: 4, sid: 1, n: 2, d: -3, t: '12:00:10' }, { user: 5, sid: 5, n: 2, d: -3, t: '18:30:10' }, { user: 6, sid: 3, n: 1, d: -3, t: '21:00:10' },

  // day -1 共 350

  { user: 3, sid: 2, n: 3, d: -1, t: '08:20:10' }, { user: 4, sid: 8, n: 2, d: -1, t: '09:00:10' }, { user: 5, sid: 4, n: 1, d: -1, t: '10:10:10' }, { user: 6, sid: 3, n: 1, d: -1, t: '11:00:10' },

];

for (const e of recentExtra) {

  const s = schedById.get(e.sid);

  const amount = e.n * s.price;

  addOrder({ user: e.user, schedId: e.sid, n: e.n, status: 3, payMethod: 'ALIPAY', createDay: e.d, createTime: e.t, payDay: e.d, payTime: e.t.slice(0, 6) + '40', seedRow: e.user });

}

// 更早的 23 笔已完成订单（day -28 ~ -7）

for (let i = 0; i < 23; i++) {

  const day = -(7 + (i % 22));

  const hh = 9 + (i % 12);

  const mm = (i * 7) % 60;

  const t = `${pad(hh)}:${pad(mm)}:10`;

  // 只能选开场日期晚于下单日的场次

  const candidates = schedules.filter((s) => s.day > day || (s.day === -1 && day < -1) ? s.day > day : false).filter((s) => s.day <= -1 || s.id <= 8);

  const pool = schedules.filter((s) => s.id <= 8 && s.day > day);

  const s = pool[i % pool.length];

  addOrder({ user: 3 + (i % 4), schedId: s.id, n: 1 + (i % 3), status: 3, payMethod: i % 2 ? 'WECHAT' : 'ALIPAY', createDay: day, createTime: t, payDay: day, payTime: t.slice(0, 6) + '40', seedRow: i + 3 });

}



// ---------- 输出 SQL ----------

const out = [];

out.push('-- =============================================================');

out.push('-- 光屿电影购票系统（GUANGYU CINEMA）—— 演示数据脚本（可反复执行）');

out.push(`-- 生成时间基准：${base.getFullYear()}-${pad(base.getMonth() + 1)}-${pad(base.getDate())}（日期均相对执行时的当天）`);

out.push('-- 演示账号：user1 ~ user5，密码均为 123456；管理员：admin / admin123（见 init.sql）');

const cityCount = new Set(venues.map((v) => v.cityCode)).size;
out.push(`-- 统计数据：用户 6、电影 8、城市 ${cityCount}、门店 ${venues.length}、影厅 ${halls.length}、排片 ${schedules.length}、订单 106、今日订单 9、今日票房 805.00`);

out.push('-- =============================================================');

out.push('USE `gy_cinema`;');

out.push('SET NAMES utf8mb4;');

out.push('');

out.push('DELETE FROM `gy_comment`;');
out.push('DELETE FROM `gy_ticket`;');
out.push('DELETE FROM `gy_price_config`;');
out.push('DELETE FROM `gy_comment_config`;');

out.push('DELETE FROM `gy_watchlist`;');

out.push('DELETE FROM `gy_audit_log`;');

out.push('DELETE FROM `gy_payment`;');

out.push('DELETE FROM `gy_order_seat`;');

out.push('DELETE FROM `gy_orders`;');

out.push('DELETE FROM `gy_schedule_seat`;');

out.push('DELETE FROM `gy_schedule`;');

out.push('DELETE FROM `gy_seat`;');
out.push('DELETE FROM `gy_hall`;');
out.push('DELETE FROM `gy_venue`;');
out.push('DELETE FROM `gy_city`;');

out.push('DELETE FROM `gy_movie`;');

out.push('DELETE FROM `gy_user` WHERE `id` <> 1;');

out.push('ALTER TABLE `gy_comment` AUTO_INCREMENT = 1;');
out.push('ALTER TABLE `gy_ticket` AUTO_INCREMENT = 1;');
out.push('ALTER TABLE `gy_price_config` AUTO_INCREMENT = 1;');
out.push('ALTER TABLE `gy_comment_config` AUTO_INCREMENT = 1;');

out.push('ALTER TABLE `gy_watchlist` AUTO_INCREMENT = 1;');

out.push('ALTER TABLE `gy_audit_log` AUTO_INCREMENT = 1;');

out.push('ALTER TABLE `gy_payment` AUTO_INCREMENT = 1;');

out.push('ALTER TABLE `gy_order_seat` AUTO_INCREMENT = 1;');

out.push('ALTER TABLE `gy_orders` AUTO_INCREMENT = 1;');

out.push('ALTER TABLE `gy_schedule_seat` AUTO_INCREMENT = 1;');

out.push('ALTER TABLE `gy_schedule` AUTO_INCREMENT = 1;');

out.push('ALTER TABLE `gy_seat` AUTO_INCREMENT = 1;');

out.push('ALTER TABLE `gy_hall` AUTO_INCREMENT = 1;');
out.push('ALTER TABLE `gy_venue` AUTO_INCREMENT = 1;');
out.push('ALTER TABLE `gy_city` AUTO_INCREMENT = 1;');

out.push('ALTER TABLE `gy_movie` AUTO_INCREMENT = 1;');

out.push('ALTER TABLE `gy_user` AUTO_INCREMENT = 7;');

out.push('');

// 价格与评价规则恢复默认
out.push('-- 价格策略与评价规则（恢复默认）');
out.push('INSERT INTO `gy_price_config` (`id`,`name`,`front_ratio`,`middle_ratio`,`back_ratio`,`couple_ratio`,`vip_ratio`,`front_percent`,`back_percent`,`enabled`,`update_time`) VALUES (1,\'默认价格策略\',0.90,1.00,0.90,1.20,1.30,25.00,25.00,1,NOW());');
out.push('INSERT INTO `gy_comment_config` (`id`,`max_per_movie`,`update_time`) VALUES (1,3,NOW());');
out.push('');



// 用户

out.push('-- 演示用户（密码均为 123456）');

out.push('INSERT INTO `gy_user` (`id`,`username`,`password`,`nickname`,`phone`,`email`,`avatar`,`role`,`status`,`create_time`,`update_time`) VALUES');

out.push(users.map((u) => `(${u.id},${q(u.username)},${q(USER_HASH)},${q(u.nickname)},${q(u.phone)},${q(u.email)},${q(u.avatar)},'USER',1,NOW(),NOW())`).join(',\n') + ';');

out.push('');



// 电影

out.push('-- 电影（7 部正在上映 + 1 部即将上映）');

out.push('INSERT INTO `gy_movie` (`id`,`title`,`original_title`,`director`,`actors`,`category`,`duration`,`language`,`region`,`release_date`,`score`,`heat`,`poster`,`description`,`status`,`is_deleted`,`create_time`,`update_time`) VALUES');

out.push(movies.map((m) => `(${m.id},${q(m.title)},${q(m.original)},${q(m.director)},${q(m.actors)},${q(m.category)},${m.duration},${q(m.language)},${q(m.region)},${q(m.release)},${m.score.toFixed(1)},${m.heat},${q(m.poster)},${q(m.desc)},${m.status},0,NOW(),NOW())`).join(',\n') + ';');

out.push('');



// 影厅

const cityMap = new Map();
for (const v of venues) {
  if (!cityMap.has(v.cityCode)) {
    cityMap.set(v.cityCode, { code: v.cityCode, name: v.cityName, initial: v.initial, sort: v.sort });
  }
}
const cities = [...cityMap.values()].sort((a, b) => a.sort - b.sort || a.code.localeCompare(b.code));
out.push('-- 城市（由门店数据汇总，后台城市管理可继续新增）');
out.push('INSERT INTO `gy_city` (`code`,`name`,`initial`,`sort`,`create_time`,`update_time`) VALUES');
out.push(cities.map((c) => `(${q(c.code)},${q(c.name)},${q(c.initial)},${c.sort},NOW(),NOW())`).join(',\n') + ';');
out.push('');

out.push('-- 影院门店（36 城 44 店：城市 / 行政区 / 商圈 / 地址）');
out.push('INSERT INTO `gy_venue` (`id`,`name`,`city_code`,`city_name`,`city_initial`,`district`,`business_area`,`address`,`subway`,`phone`,`open_hours`,`tags`,`sort`,`status`,`create_time`,`update_time`) VALUES');
out.push(venues.map((v) => `(${v.id},${q(v.name)},${q(v.cityCode)},${q(v.cityName)},${q(v.initial)},${q(v.district)},${q(v.area)},${q(v.address)},${q(v.subway)},${q(v.phone)},${q(v.hours)},${q(v.tags)},${v.sort},1,NOW(),NOW())`).join(',\n') + ';');
out.push('');
out.push('-- 影厅（每个门店 3 个影厅）');

out.push('INSERT INTO `gy_hall` (`id`,`venue_id`,`name`,`type`,`row_count`,`col_count`,`status`,`create_time`,`update_time`) VALUES');

out.push(halls.map((h) => `(${h.id},${h.venueId},${q(h.name)},${q(h.type)},${h.rows},${h.cols},1,NOW(),NOW())`).join(',\n') + ';');

out.push('');



// 座位模板

out.push('-- 座位模板（1号厅：B排4-7座VIP，C-H排5-6座情侣；2号厅：B排4-7座VIP；3号厅：全普通）');

out.push('INSERT INTO `gy_seat` (`hall_id`,`row_num`,`col_num`,`seat_type`,`create_time`,`update_time`) VALUES');

const seatRows = [];

for (const h of halls) for (const st of hallSeats[h.id]) seatRows.push(`(${h.id},${st.row},${st.col},${st.type},NOW(),NOW())`);

out.push(seatRows.join(',\n') + ';');

out.push('');



// 排片

out.push(`-- 排片（共 ${schedules.length} 场：中心店 32 场含 1 场已取消演示，其余门店未来 7 天各 4 场/天）`);

out.push('INSERT INTO `gy_schedule` (`id`,`movie_id`,`hall_id`,`start_time`,`end_time`,`version`,`price`,`status`,`create_time`,`update_time`) VALUES');

out.push(schedules.map((s) => `(${s.id},${s.movieId},${s.hallId},${ts(s.day, s.time)},${ts(s.endDay, s.endTime)},${q(s.version)},${s.price.toFixed(2)},${s.status},NOW(),NOW())`).join(',\n') + ';');

out.push('');



// 场次座位

out.push('-- 场次座位（每个场次按影厅模板生成）');

const STATUS_SQL = (st) => (st === 1 ? 'NOW()' : 'NOW()');

for (let i = 0; i < allSchedSeats.length; i += 400) {

  const chunk = allSchedSeats.slice(i, i + 400);

  out.push('INSERT INTO `gy_schedule_seat` (`id`,`schedule_id`,`row_num`,`col_num`,`seat_type`,`status`,`version`,`create_time`,`update_time`) VALUES');

  out.push(chunk.map((s) => `(${s.id},${s.scheduleId},${s.row},${s.col},${s.type},${s.status},0,NOW(),NOW())`).join(',\n') + ';');

}

out.push('');



// 订单

out.push('-- 订单（共 106 笔：今日 9 笔 = 8 笔已支付 805.00 元 + 1 笔待支付）');

out.push('INSERT INTO `gy_orders` (`id`,`order_no`,`user_id`,`schedule_id`,`movie_id`,`hall_id`,`seat_info`,`ticket_count`,`total_amount`,`status`,`pay_method`,`pay_time`,`refund_time`,`expire_time`,`create_time`,`update_time`) VALUES');

out.push(orders.map((o) => {

  const s = schedById.get(o.schedId);

  const seatInfo = o.seats.map((x) => x.label).join('、');

  const payMethod = ['ALIPAY', 'WECHAT'].includes(o.payMethod) ? q(o.payMethod) : 'NULL';

  const payTime = o.payDay !== undefined ? ts(o.payDay, o.payTime) : 'NULL';

  const refundTime = o.refundDay !== undefined ? ts(o.refundDay, o.refundTime) : 'NULL';

  const createTime = o.pending ? 'NOW()' : ts(o.createDay, o.createTime);

  const expireTime = o.pending ? 'DATE_ADD(NOW(), INTERVAL 15 MINUTE)' : (o.status === 0 ? ts(o.createDay, o.createTime) : 'NULL');

  return `(${o.id},${q(o.orderNo)},${o.user}*1,${o.schedId},${s.movieId},${s.hallId},${q(seatInfo)},${o.ticketCount},${o.total.toFixed(2)},${o.status},${payMethod},${payTime},${refundTime},${expireTime},${createTime},${createTime})`;

}).map((x) => x.replace('*1', '')).join(',\n') + ';');

out.push('');



// 订单座位

out.push('-- 订单座位');

out.push('INSERT INTO `gy_order_seat` (`order_id`,`schedule_seat_id`,`row_num`,`col_num`,`seat_label`,`seat_type`,`price`,`zone`,`create_time`) VALUES');

const orderSeatRows = [];

for (const o of orders) {
  const s = schedById.get(o.schedId);
  const hall = hallsById.get(s.hallId);
  const rows = hall ? hall.rows : 8;
  for (const x of o.seats) {
    const zone = x.row <= Math.round(rows * 0.25) ? 'front' : (x.row > rows - Math.round(rows * 0.25) ? 'back' : 'middle');
    const unit = (o.total / (o.ticketCount || 1)).toFixed(2);
    const hs = hall ? hallSeats[hall.id].find((t) => t.row === x.row && t.col === x.col) : null;
    const seatType = hs ? hs.type : 1;
    orderSeatRows.push(`(${o.id},${x.seatId},${x.row},${x.col},${q(x.label)},${seatType},${unit},${q(zone)},NOW())`);
  }
}

for (let i = 0; i < orderSeatRows.length; i += 300) out.push(orderSeatRows.slice(i, i + 300).join(',\n') + ';');

out.push('');



// 支付记录

out.push('-- 支付记录（待支付/已取消订单不产生支付流水）');

out.push('INSERT INTO `gy_payment` (`order_id`,`payment_no`,`method`,`amount`,`status`,`pay_time`,`refund_time`,`create_time`) VALUES');

let paySeq = 0;

const payRows = [];

for (const o of orders) {

  if (![1, 2, 3].includes(o.status)) continue;

  paySeq++;

  const digit = (ymd(o.payDay) + o.payTime.replace(/:/g, ''));

  const pno = `PAY${digit}${pad(1000 + paySeq, 5)}`;

  const status = o.status === 2 ? 2 : 1;

  const refund = o.refundDay !== undefined ? ts(o.refundDay, o.refundTime) : 'NULL';

  payRows.push(`(${o.id},${q(pno)},${q(o.payMethod)},${o.total.toFixed(2)},${status},${ts(o.payDay, o.payTime)},${refund},${ts(o.payDay, o.payTime)})`);

}

out.push(payRows.join(',\n') + ';');

out.push('');



// 评论

out.push('-- 评论（13 条，其中 user1 的 4 条可在“我的评价”中查看）');

out.push('INSERT INTO `gy_comment` (`user_id`,`movie_id`,`order_id`,`rating`,`content`,`status`,`is_deleted`,`create_time`,`update_time`) VALUES');

const cRows = [];

for (const o of orders) {

  if (!o.comment) continue;

  const s = schedById.get(o.schedId);

  const c = o.comment;

  cRows.push(`(${o.user},${s.movieId},${o.id},${c.rating.toFixed(1)},${q(c.content)},1,0,${ts(c.day, c.time)},${ts(c.day, c.time)})`);

}

out.push(cRows.join(',\n') + ';');

out.push('');

// 想看片单演示数据（光屿电影自有功能）

out.push('-- 想看片单演示数据（user1 想看 2 部）');

out.push('INSERT INTO `gy_watchlist` (`user_id`,`movie_id`,`mark_type`,`create_time`) VALUES (2,2,1,DATE_SUB(NOW(), INTERVAL 2 DAY)),(2,4,1,DATE_SUB(NOW(), INTERVAL 1 DAY));');

out.push('');



out.push('-- 完成');

out.push('');



fs.writeFileSync(path.join(__dirname, 'demo.sql'), out.join('\n'), 'utf8');



// 控制台核对

const todayOrders = orders.filter((o) => o.pending || o.createDay === 0);

const todayBox = orders.filter((o) => [1, 3].includes(o.status) && o.payDay === 0).reduce((a, b) => a + b.total, 0);

console.log('orders:', orders.length, 'todayOrders:', todayOrders.length, 'todayBoxOffice:', todayBox.toFixed(2));

console.log('status counts:', [0, 1, 2, 3, 4].map((st) => `${st}:${orders.filter((o) => o.status === st).length}`).join(' '));

console.log('comments:', cRows.length, 'scheduleSeats:', allSchedSeats.length, 'payments:', payRows.length);

const trend = {};

for (const o of orders) {

  if (![1, 3].includes(o.status) || o.payDay === undefined) continue;

  if (o.payDay < -6) continue;

  const k = o.payDay;

  trend[k] = (trend[k] || 0) + o.total;

}

console.log('7-day trend:', Object.keys(trend).sort((a, b) => a - b).map((k) => `${k}:${trend[k]}`).join(' '));
