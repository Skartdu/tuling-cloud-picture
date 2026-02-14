<template>
  <div class="vip-exchange-container">
    <!-- 页面标题 -->
    <div class="page-header">
      <h2>会员兑换</h2>
      <p class="desc">兑换专业版会员，解锁更多存储空间和AI功能</p>
    </div>

    <!-- 会员权益卡片 -->
    <a-card title="会员权益" class="benefit-card">
      <a-list bordered>
        <a-list-item>
          <CloudOutlined style="color: #1890ff;"/>
          <span class="benefit-text">专业版空间：<strong>1000.00 MB</strong></span>
        </a-list-item>
        <a-list-item>
          <PictureOutlined style="color: #fa8c16;"/>
          <span class="benefit-text">可上传图片数量：<strong>1000 张</strong></span>
        </a-list-item>
        <a-list-item>
          <AndroidOutlined style="color: #722ed1;" />
          <span class="benefit-text">AI编辑图片功能：<strong>√ 解锁</strong></span>
        </a-list-item>
      </a-list>
    </a-card>

    <!-- 兑换表单：未登录用户禁用提交按钮 -->
    <a-card class="exchange-form-card">
      <a-form
        :model="formData"
        layout="vertical"
        @finish="handleExchange"
        :disabled="loading || !loginUserStore.loginUser.id"
      >
        <!-- 未登录提示 -->
        <div v-if="!loginUserStore.loginUser.id" class="unlogin-tip">
          <a-alert
            message="请先登录后再兑换会员"
            type="warning"
            show-icon
            style="margin-bottom: 16px;"
          />
        </div>

        <a-form-item
          label="会员兑换码"
          name="exchangeCode"
          :rules="[{ required: true, message: '请输入兑换码' }]"
        >
          <a-input
            v-model:value="formData.vipCode"
            placeholder="请输入会员兑换码"
            allow-clear
            :disabled="!loginUserStore.loginUser.id"
          />
        </a-form-item>

        <a-form-item>
          <a-button
            type="primary"
            html-type="submit"
            style="width: 100%; height: 40px; font-size: 16px;"
            :loading="loading"
            :disabled="!loginUserStore.loginUser.id"
            @click="handleExchange"
          >
            <template v-if="!loginUserStore.loginUser.id">请登录</template>
            <template v-else>立即兑换</template>
          </a-button>
        </a-form-item>
      </a-form>

      <!-- 提示信息 -->
      <div class="tips">
        <a-alert
          message="温馨提示"
          description="兑换码仅可使用一次，兑换成功后会员有效期自动延长1年"
          type="info"
          show-icon
          size="small"
        />
      </div>
    </a-card>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import { useRouter } from 'vue-router'
import { useLoginUserStore } from '@/stores/useLoginUserStore.ts'
import { vipExchangeUsingPost } from '@/api/userController.ts'
import {AndroidOutlined,CloudOutlined,PictureOutlined} from  '@ant-design/icons-vue'

// 登录用户信息
const loginUserStore = useLoginUserStore()
const router = useRouter()

// 加载状态
const loading = ref(false)

// 兑换表单数据
const formData = reactive<API.VipExchangeRequest>({
  vipCode: ''
})

// 页面加载时拉取用户信息（无论是否登录）
onMounted(() => {
  loginUserStore.fetchLoginUser()
})

// 提交兑换
const handleExchange = async () => {
  const loginUser = loginUserStore.loginUser

  // 1. 未登录：提示并跳转登录页（表单已禁用，此为兜底）
  if (!loginUser.id) {
    message.warning('请先登录后再兑换会员')
    return router.push('/user/login')
  }

  // 2. 校验兑换码
  const code = formData.vipCode.trim()
  if (!code) {
    message.error('请输入有效的兑换码')
    return
  }

  loading.value = true
  try {
    // 调用兑换接口
    const res = await vipExchangeUsingPost(formData)
    if (res.data.code === 0 && res.data.data) {
      message.success('会员兑换成功！')
      // 刷新用户信息 + 跳转我的空间
      loginUserStore.fetchLoginUser()
      setTimeout(() => {
        router.push('/my_space')
      }, 1500)
    } else {
      message.error(`兑换失败：${res.data.message || '兑换码无效'}`)
    }
  } catch (error) {
    message.error('兑换失败：网络异常，请稍后重试')
  } finally {
    loading.value = false
    // 重置表单
    formData.vipCode = ''
  }
}
</script>

<style scoped>
.vip-exchange-container {
  max-width: 600px;
  margin: 40px auto;
  padding: 0 20px;
}

.page-header {
  text-align: center;
  margin-bottom: 30px;
}
/* ========== 核心修改：覆盖列表项默认布局 ========== */
/* 1. 强制列表项靠左对齐，取消两端对齐 */
:deep(.ant-list-item) {
  justify-content: flex-start !important; /* 关键：覆盖 space-between */
  padding: 12px 16px !important;
}
.page-header h2 {
  color: #1f2937;
  margin-bottom: 8px;
}

.page-header .desc {
  color: #6b7280;
  font-size: 14px;
}

.benefit-card {
  margin-bottom: 20px;
}

.benefit-text {
  margin-left: 8px;
  font-size: 14px;
}

.exchange-form-card {
  padding: 20px;
}

.unlogin-tip {
  margin-bottom: 16px;
}

.tips {
  margin-top: 16px;
}

:deep(.ant-list-item) {
  padding: 12px 16px;
}

:deep(.ant-alert) {
  margin-bottom: 0;
}

/* 禁用状态下的输入框/按钮样式优化 */
:deep(.ant-input-disabled) {
  background-color: #f5f5f5 !important;
}

:deep(.ant-btn-disabled) {
  background-color: #f5f5f5 !important;
  border-color: #d9d9d9 !important;
  color: #999 !important;
}
</style>
