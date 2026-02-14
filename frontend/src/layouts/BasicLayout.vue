<template>
  <div id="basicLayout">
    <a-layout style="min-height: 100vh">
      <a-layout-header class="header">
        <GlobalHeader/>
      </a-layout-header>
      <a-layout>
        <GlobalSider class="sider" />
        <a-layout-content class="content">
          <router-view />
        </a-layout-content>
      </a-layout>
      <a-layout-footer class="footer">
        <a href="https://github.com/Skartdu" target="_blank">开源地址</a>
      </a-layout-footer>
    </a-layout>
  </div>
</template>

<script setup lang="ts">

import GlobalHeader from '@/components/GlobalHeader.vue'
import GlobalSider from '@/components/GlobalSider.vue'
</script>

<style scoped>
#basicLayout .header{
  padding-inline: 20px;
  background: white;
  color: unset;
  margin-bottom: 1px;
}
#basicLayout .content{
  padding: 28px;
  margin-bottom: 28px;
  background: linear-gradient(to right,#fefefe,#fff);

}
#basicLayout .sider {
  background: #fff;
  padding-top: 20px;
  border-right: 0.5px solid #eee;

}

#basicLayout .footer {
  background: #efefef;
  padding: 16px;
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  text-align: center;
}

#basicLayout :deep(.ant-menu-root) {
  border-bottom: none !important;
  border-inline-end: none !important;
}
/* 精准覆盖Antd侧边栏子容器的像素偏移样式，解决多余线问题 */
#basicLayout :deep(.ant-layout .ant-layout-sider-children) {
  margin-top: 0 !important; /* 重置负边距，核心解决代码 */
  padding-top: 0 !important; /* 同步重置内边距，恢复正常布局 */
  height: 100% !important; /* 保留高度100%，不影响原有布局 */
}

</style>
