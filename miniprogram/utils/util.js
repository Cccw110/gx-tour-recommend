/** 通用工具方法 */

function pad(n) {
  return n < 10 ? '0' + n : '' + n;
}

/** 格式化日期：2026-10-19 / 2026-10-19 08:30 */
function formatDate(value, withTime) {
  if (!value) return '';
  const normalized = String(value).replace(/-/g, '/').replace('T', ' ');
  const d = new Date(normalized);
  if (isNaN(d.getTime())) {
    return String(value).slice(0, 10);
  }
  const date = `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
  if (!withTime) return date;
  return `${date} ${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

/** 相对时间：刚刚 / 3小时前 / 2天前 / 日期 */
function relativeTime(value) {
  if (!value) return '';
  const normalized = String(value).replace(/-/g, '/').replace('T', ' ');
  const target = new Date(normalized).getTime();
  if (isNaN(target)) return String(value).slice(0, 10);
  const diff = Date.now() - target;
  const minute = 60 * 1000;
  const hour = 60 * minute;
  const day = 24 * hour;
  if (diff < minute) return '刚刚';
  if (diff < hour) return Math.floor(diff / minute) + '分钟前';
  if (diff < day) return Math.floor(diff / hour) + '小时前';
  if (diff < 7 * day) return Math.floor(diff / day) + '天前';
  return formatDate(value);
}

/** "春,夏,秋" -> ["春","夏","秋"] */
function splitTags(str) {
  if (!str) return [];
  return String(str)
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean);
}

/** 数字千分位（浏览量等） */
function formatCount(n) {
  const num = Number(n || 0);
  if (num < 1000) return String(num);
  if (num < 10000) return (num / 1000).toFixed(1) + 'k';
  return (num / 10000).toFixed(1) + 'w';
}

module.exports = { formatDate, relativeTime, splitTags, formatCount };
