<template>
  <footer class="app-footer">
    <div class="gx-container footer-inner">
      <div class="footer-brand">
        <strong>广西风景导览系统</strong>
        <p>在线浏览广西十四地市山水风光，规划属于你的壮乡之旅。</p>
      </div>
      <div class="footer-links">
        <div>
          <h4>快速导航</h4>
          <router-link to="/">首页地图</router-link>
          <router-link to="/explore">探索景点</router-link>
          <router-link to="/routes">线路攻略</router-link>
        </div>
        <div>
          <h4>热门目的地</h4>
          <router-link to="/explore?cityKey=guilin">桂林山水</router-link>
          <router-link to="/explore?cityKey=beihai">北海银滩</router-link>
          <router-link to="/explore?cityKey=chongzuo">德天瀑布</router-link>
        </div>
      </div>
    </div>
    <div class="footer-bottom">
      <div class="gx-container">© {{ year }} 广西风景导览系统 · 毕业设计作品 · 数据仅供学习交流</div>
    </div>
  </footer>
</template>

<script setup>
const year = new Date().getFullYear()
</script>

<style scoped>
.app-footer {
  margin-top: 60px;
  background: #10312c;
  color: rgba(255, 255, 255, 0.78);
}

.footer-inner {
  display: flex;
  justify-content: space-between;
  gap: 40px;
  padding-top: 46px;
  padding-bottom: 34px;
}

.footer-brand strong {
  display: block;
  margin-bottom: 10px;
  color: #fff;
  font-size: 18px;
  letter-spacing: 1px;
}

.footer-brand p {
  margin: 0;
  max-width: 320px;
  font-size: 13px;
  line-height: 1.8;
  color: rgba(255, 255, 255, 0.6);
}

.footer-links {
  display: flex;
  gap: 70px;
}

.footer-links h4 {
  margin: 0 0 14px;
  color: #fff;
  font-size: 14px;
}

.footer-links a {
  display: block;
  margin-bottom: 9px;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.62);
  transition: color 0.2s ease;
}

.footer-links a:hover {
  color: var(--gx-accent);
}

.footer-bottom {
  border-top: 1px solid rgba(255, 255, 255, 0.1);
  padding: 16px 0;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.45);
}

@media (max-width: 760px) {
  .footer-inner {
    flex-direction: column;
    gap: 26px;
  }

  .footer-links {
    gap: 40px;
  }
}
</style>
