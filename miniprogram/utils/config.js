/**
 * 全局配置
 * 开发期：微信开发者工具 -> 详情 -> 本地设置 -> 勾选「不校验合法域名、web-view（业务域名）、TLS 版本以及 HTTPS 证书」
 * 真机预览时请将 BASE_URL 换成可外网访问的 https 域名，并在小程序后台配置 request 合法域名。
 */
const BASE_URL = 'http://localhost:8080/api';

module.exports = {
  BASE_URL
};
