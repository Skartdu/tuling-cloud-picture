<template>
  <div class="user-info-container">
    <!-- 页面头部 -->
    <a-page-header
      title="个人中心"
      sub-title="Personal Center"
      style="margin-bottom: 20px"
    />

    <!-- 主内容卡片 -->
    <a-card bordered :style="{ maxWidth: 800, margin: '0 auto' }">
      <!-- 头像区域 -->
      <div class="avatar-wrapper" style="text-align: center; margin-bottom: 30px">
        <div class="avatar-box" style="position: relative; display: inline-block">
          <a-avatar
            :src="userInfo.userAvatar || 'https://q1.itc.cn/q_70/images03/20250630/d69063091f624f57b8b4ba54506739c6.jpeg'"
            :size="120"
          >
          </a-avatar>
          <!-- 头像编辑按钮：添加点击事件 -->
          <a-button
            type="primary"
            shape="circle"
            size="small"
            style="position: absolute; right: 0; bottom: 0; z-index: 10"
            @click="openAvatarUploadModal"
          >
            <EditOutlined />
          </a-button>
        </div>
        <div v-if="!userInfo.userAvatar" style="margin-top: 8px; color: #999; font-size: 12px">
          默认头像
        </div>
      </div>

      <!-- 基础信息区域 -->
      <a-descriptions
        title="基础信息"
        :column="1"
        bordered
        style="margin-bottom: 20px"
      >
        <a-descriptions-item label="用户ID">
          {{ userInfo.id || '暂无' }}
        </a-descriptions-item>
        <a-descriptions-item label="用户账号">
          {{ userInfo.userAccount || '暂无' }}
        </a-descriptions-item>
        <!-- 用户名称：可点击修改 -->
        <a-descriptions-item label="用户名称">
          <div style="display: flex; justify-content: space-between; align-items: center; width: 100%; cursor: pointer" @click="openNameModal">
            {{ userInfo.userName || '未设置' }}
            <RightOutlined style="color: #999" />
          </div>
        </a-descriptions-item>
        <!-- 用户简介：可点击修改 -->
        <a-descriptions-item label="用户简介">
          <div style="display: flex; justify-content: space-between; align-items: center; width: 100%; cursor: pointer" @click="openProfileModal">
            {{ userInfo.userProfile || '该用户暂无简介~' }}
            <RightOutlined style="color: #999" />
          </div>
        </a-descriptions-item>
        <a-descriptions-item label="用户角色">
          <a-tag :color="userInfo.userRole === 'admin' ? 'red' : 'blue'">
            {{ userInfo.userRole === 'admin' ? '管理员' : (userInfo.userRole === 'vip' ? '会员' : '普通用户') }}
          </a-tag>
        </a-descriptions-item>
        <a-descriptions-item label="账户安全">
          <a-button type="link" size="small" @click="openPwdModal">修改密码</a-button>
        </a-descriptions-item>
      </a-descriptions>

      <!-- 会员信息区域 -->
      <a-descriptions
        title="会员信息"
        :column="1"
        bordered
      >
        <a-descriptions-item label="会员编号">
          {{ userInfo.vipNumber || '非会员' }}
        </a-descriptions-item>
        <a-descriptions-item label="会员到期时间">
          <template v-if="userInfo.vipExpireTime">
            {{ formatTime(userInfo.vipExpireTime) }}
            <a-tag
              :color="isVipExpired ? 'red' : 'green'"
              style="margin-left: 8px"
              size="small"
            >
              {{ isVipExpired ? '已过期' : '有效期内' }}
            </a-tag>
          </template>
          <template v-else>
            非会员
          </template>
        </a-descriptions-item>
      </a-descriptions>
    </a-card>

    <!-- 头像上传弹窗 -->
    <a-modal
      v-model:open="avatarModalVisible"
      title="更换头像"
      width="400px"
      :mask-closable="false"
      :footer="null"
    >
      <PictureUpload
        :picture="avatarPicture"
        :onSuccess="handleAvatarUploadSuccess"
      />
    </a-modal>

    <!-- 用户名修改弹窗 -->
    <a-modal
      v-model:open="nameModalVisible"
      title="修改用户名"
      width="400px"
      :mask-closable="false"
      @ok="submitNameEdit"
      @cancel="nameModalVisible = false"
    >
      <a-form :model="nameForm" layout="vertical">
        <a-form-item label="新用户名" :rules="[{ required: true, message: '请输入用户名' }, { max: 20, message: '用户名不能超过20个字符' }]">
          <a-input v-model:value="nameForm.userName" placeholder="请输入新的用户名" maxlength="20" />
        </a-form-item>
      </a-form>
    </a-modal>

    <!-- 简介修改弹窗 -->
    <a-modal
      v-model:open="profileModalVisible"
      title="修改用户简介"
      width="400px"
      :mask-closable="false"
      @ok="submitProfileEdit"
      @cancel="profileModalVisible = false"
    >
      <a-form :model="profileForm" layout="vertical">
        <a-form-item label="用户简介">
          <a-textarea
            v-model:value="profileForm.userProfile"
            placeholder="请输入新的用户简介"
            :autoSize="{ minRows: 3, maxRows: 6 }"
            maxlength="200"
          />
        </a-form-item>
      </a-form>
    </a-modal>

    <!-- 密码修改弹窗 -->
    <a-modal
      v-model:open="pwdModalVisible"
      title="修改密码"
      width="400px"
      :mask-closable="false"
      @ok="submitPwdEdit"
      @cancel="pwdModalVisible = false"
    >
      <a-form :model="pwdForm" layout="vertical" :rules="pwdRules">
        <a-form-item label="原始密码" name="originalPassword">
          <a-input-password v-model:value="pwdForm.originalPassword" placeholder="请输入原始密码" />
        </a-form-item>
        <a-form-item label="新密码" name="userPassword">
          <a-input-password v-model:value="pwdForm.userPassword" placeholder="请输入新密码（至少8位）" />
        </a-form-item>
        <a-form-item label="确认新密码" name="confirmPassword">
          <a-input-password v-model:value="pwdForm.confirmPassword" placeholder="请再次输入新密码" />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, reactive } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { message, FormInstance } from 'ant-design-vue'
import { EditOutlined, RightOutlined } from '@ant-design/icons-vue'
import { useLoginUserStore } from '@/stores/useLoginUserStore.ts'
import PictureUpload from '@/components/PictureUpload.vue'
import { updateUserInfoUsingPost } from '@/api/userController.ts'

// 获取store中的用户信息
const loginUserStore = useLoginUserStore()
const userInfo = ref<API.LoginUserVO>(loginUserStore.loginUser || {})

// 路由实例
const route = useRoute()
const router = useRouter()

// ===================== 头像上传相关 =====================
const avatarModalVisible = ref<boolean>(false)
const avatarPicture = ref<API.PictureVO>({})

const openAvatarUploadModal = () => {
  avatarPicture.value = {
    url: userInfo.value.userAvatar || '',
    id: undefined
  }
  avatarModalVisible.value = true
}

const handleAvatarUploadSuccess = async (newPicture: API.PictureVO) => {
  if (!newPicture.url || !userInfo.value.id) {
    message.error('头像更新失败：参数缺失')
    return
  }
  try {
    const res = await updateUserInfoUsingPost({
      id: userInfo.value.id,
      userAvatar: newPicture.url
    })
    if (res.data.code === 0 && res.data.data) {
      userInfo.value.userAvatar = newPicture.url
      loginUserStore.loginUser = userInfo.value
      message.success('头像更换成功')
      avatarModalVisible.value = false
    } else {
      message.error('头像更新失败：' + res.data.message)
    }
  } catch (error) {
    message.error('头像更新失败：网络异常')
  }
}

// ===================== 用户名修改相关 =====================
const nameModalVisible = ref<boolean>(false)
const nameForm = reactive<API.UserInfoUpdateRequest>({
  id: undefined,
  userName: ''
})

// 打开用户名修改弹窗
const openNameModal = () => {
  if (!userInfo.value.id) {
    message.error('用户信息异常，请重新登录')
    return
  }
  // 初始化表单值
  nameForm.id = userInfo.value.id
  nameForm.userName = userInfo.value.userName || ''
  nameModalVisible.value = true
}

// 提交用户名修改
const submitNameEdit = async () => {
  if (!nameForm.userName.trim() || !nameForm.id) {
    message.error('请输入有效的用户名')
    return
  }
  try {
    const res = await updateUserInfoUsingPost({
      id: nameForm.id,
      userName: nameForm.userName.trim()
    })
    if (res.data.code === 0 && res.data.data) {
      // 更新本地信息
      userInfo.value.userName = nameForm.userName.trim()
      loginUserStore.loginUser = userInfo.value
      message.success('用户名修改成功')
      nameModalVisible.value = false
    } else {
      message.error('用户名修改失败：' + res.data.message)
    }
  } catch (error) {
    message.error('用户名修改失败：网络异常')
  }
}

// ===================== 简介修改相关 =====================
const profileModalVisible = ref<boolean>(false)
const profileForm = reactive<API.UserInfoUpdateRequest>({
  id: undefined,
  userProfile: ''
})

// 打开简介修改弹窗
const openProfileModal = () => {
  if (!userInfo.value.id) {
    message.error('用户信息异常，请重新登录')
    return
  }
  // 初始化表单值
  profileForm.id = userInfo.value.id
  profileForm.userProfile = userInfo.value.userProfile || ''
  profileModalVisible.value = true
}

// 提交简介修改
const submitProfileEdit = async () => {
  if (!profileForm.id) {
    message.error('用户信息异常')
    return
  }
  try {
    const res = await updateUserInfoUsingPost({
      id: profileForm.id,
      userProfile: profileForm.userProfile.trim()
    })
    if (res.data.code === 0 && res.data.data) {
      // 更新本地信息
      userInfo.value.userProfile = profileForm.userProfile.trim()
      loginUserStore.loginUser = userInfo.value
      message.success('用户简介修改成功')
      profileModalVisible.value = false
    } else {
      message.error('用户简介修改失败：' + res.data.message)
    }
  } catch (error) {
    message.error('用户简介修改失败：网络异常')
  }
}

// ===================== 密码修改相关 =====================
const pwdModalVisible = ref<boolean>(false)
const pwdForm = reactive({
  originalPassword: '', // 原始密码
  userPassword: '',     // 新密码
  confirmPassword: ''   // 确认新密码
})

// 密码校验规则（匹配后端逻辑）
const pwdRules = {
  originalPassword: [{ required: true, message: '请输入原始密码' }],
  userPassword: [
    { required: true, message: '请输入新密码' },
    { min: 8, message: '新密码长度至少8位' }
  ],
  confirmPassword: [
    { required: true, message: '请确认新密码' },
    {
      validator: (rule: any, value: string) => {
        if (!value) {
          return Promise.reject('请确认新密码')
        }
        if (value !== pwdForm.userPassword) {
          return Promise.reject('两次输入的密码不一致')
        }
        return Promise.resolve()
      }
    }
  ]
}

// 打开密码修改弹窗
const openPwdModal = () => {
  if (!userInfo.value.id) {
    message.error('用户信息异常，请重新登录')
    return
  }
  // 重置表单
  pwdForm.originalPassword = ''
  pwdForm.userPassword = ''
  pwdForm.confirmPassword = ''
  pwdModalVisible.value = true
}

// 提交密码修改
const submitPwdEdit = async () => {
  // 前置校验
  if (!pwdForm.originalPassword || !pwdForm.userPassword || !pwdForm.confirmPassword) {
    message.error('请填写完整的密码信息')
    return
  }
  if (pwdForm.userPassword !== pwdForm.confirmPassword) {
    message.error('两次输入的新密码不一致')
    return
  }
  if (pwdForm.userPassword.length < 8) {
    message.error('新密码长度至少8位')
    return
  }

  try {
    const res = await updateUserInfoUsingPost({
      id: userInfo.value.id,
      originalPassword: pwdForm.originalPassword,
      userPassword: pwdForm.userPassword
    })
    if (res.data.code === 0 && res.data.data) {
      message.success('密码修改成功，请重新登录')
      pwdModalVisible.value = false
      loginUserStore.setLoginUser({
        userName: '未登录',
      })
      router.replace('/user/login')
    } else {
      message.error('密码修改失败：' + res.data.message)
    }
  } catch (error) {
    message.error('密码修改失败：网络异常')
  }
}

// 格式化时间字符串
const formatTime = (timeStr?: string) => {
  if (!timeStr) return ''
  try {
    const date = new Date(timeStr)
    return `${date.getFullYear()}-${(date.getMonth() + 1).toString().padStart(2, '0')}-${date.getDate().toString().padStart(2, '0')} ${date.getHours().toString().padStart(2, '0')}:${date.getMinutes().toString().padStart(2, '0')}:${date.getSeconds().toString().padStart(2, '0')}`
  } catch (e) {
    return '时间格式错误'
  }
}

// 计算属性：判断会员是否过期
const isVipExpired = computed(() => {
  if (!userInfo.value.vipExpireTime) return false
  try {
    const expireTime = new Date(userInfo.value.vipExpireTime)
    const now = new Date()
    return expireTime < now
  } catch (e) {
    return true
  }
})

// 校验用户信息和路由参数
const getUserInfo = () => {
  const userId = route.params.id as string
  const storeUserId = userInfo.value.id?.toString() || ''
  if (!userId || (storeUserId && storeUserId !== userId)) {
    message.error('用户信息不匹配，请重新登录')
    router.replace('/user/login')
    return
  }

  if (!userInfo.value.id) {
    message.error('请先登录')
    router.replace('/user/login')
  }
}

// 页面挂载时校验信息
onMounted(() => {
  getUserInfo()
})
</script>

<style scoped>
.user-info-container {
  padding: 20px;
  background-color: #f5f5f5;
  min-height: calc(100vh - 64px);
}

.avatar-wrapper {
  position: relative;
  display: inline-block;
  width: 100%;
}
:deep(.ant-avatar) {
  border: 2px solid #e8e8e8;
}

:deep(.ant-page-header) {
  background: #fff;
  padding: 16px 24px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

:deep(.ant-card) {
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

/* 弹窗样式适配 */
:deep(.ant-modal-body) {
  padding: 20px;
  text-align: left;
}

:deep(.ant-descriptions-item-label) {
  width: 250px !important;
}

/* 表单样式优化 */
:deep(.ant-form-item) {
  margin-bottom: 16px;
}
</style>
