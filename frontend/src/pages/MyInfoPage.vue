<template>
  <div id="myInfo">
    <p>正在跳转，请稍候...</p>
  </div>
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { useLoginUserStore } from '@/stores/useLoginUserStore'

const router = useRouter()
const loginUserStore = useLoginUserStore()

// 检查用户是否有个人中心
const checkUserInfo = async () => {
  const loginUser = loginUserStore.loginUser
  if (!loginUser?.id) {
    router.replace('/user/login')
    message.warn('请先登录')
  }else{
    router.replace(`/user/info/${loginUser.id}`)
  }
}

// 在页面加载时检查用户
onMounted(() => {
  checkUserInfo()
})
</script>


<style scoped>

</style>
