<template>
  <a-modal
    v-model:open="visible"
    title="会员兑换"
    width="500px"
    :mask-closable="false"
    :footer="null"
  >
    <!-- 会员权益展示 -->
    <div class="vip-benefit" style="margin-bottom: 20px; padding: 16px; background: #f5f8ff; border-radius: 8px;">
      <h3 style="margin: 0 0 12px 0; color: #1890ff;">会员权益</h3>
      <ul style="margin: 0; padding-left: 20px; line-height: 1.8;">
        <li>专业版空间：<strong>1000.00 MB</strong></li>
        <li>可上传图片数量：<strong>1000 张</strong></li>
        <li>AI编辑图片功能：<strong>√ 解锁</strong></li>
      </ul>
    </div>

    <!-- 兑换码表单 -->
    <a-form
      :model="formData"
      layout="vertical"
      @finish="handleExchange"
      style="margin-bottom: 16px;"
    >
      <a-form-item
        label="兑换码"
        name="exchangeCode"
        :rules="[{ required: true, message: '请输入兑换码' }]"
      >
        <a-input
          v-model:value="formData.vipCode"
          placeholder="请输入会员兑换码"
          allow-clear
        />
      </a-form-item>
      <a-form-item>
        <a-button
          type="primary"
          html-type="submit"
          style="width: 100%"
          :loading="loading"
          @click="handleExchange"
        >
          立即兑换
        </a-button>
      </a-form-item>
    </a-form>

  </a-modal>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { message } from 'ant-design-vue'
import { vipExchangeUsingPost } from '@/api/userController.ts'

// 弹窗显隐控制
const visible = ref<boolean>(false)
// 加载状态
const loading = ref<boolean>(false)
// 兑换表单数据
const formData = reactive<API.VipExchangeRequest>({
  vipCode: ''
})

// 打开弹窗方法（供父组件调用）
const openModal = () => {
  // 重置表单
  formData.vipCode = ''
  visible.value = true
}

// 提交兑换
const handleExchange = async () => {
  if (!formData.vipCode.trim()) {
    message.error('请输入兑换码')
    return
  }

  loading.value = true
  try {
    const res = await vipExchangeUsingPost(formData)
    if (res.data.code === 0 && res.data.data) {
      message.success('会员兑换成功！')
      visible.value = false
      // 兑换成功后可通知父组件刷新数据（如需要）
      emit('exchangeSuccess')
    } else {
      message.error('兑换失败：' + (res.data.message || '兑换码无效'))
    }
  } catch (error) {
    message.error('兑换失败：网络异常，请稍后重试')
  } finally {
    loading.value = false
  }
}

// 定义事件（供父组件监听）
const emit = defineEmits(['exchangeSuccess'])

// 暴露方法给父组件
defineExpose({
  openModal
})
</script>

<style scoped>
.vip-benefit {
  border: 1px solid #e8f4ff;
}
</style>
