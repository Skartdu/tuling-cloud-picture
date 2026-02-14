<template>
  <a-modal
    class="image-ai-edit"
    v-model:visible="visible"
    title="AI 图片编辑"
    :footer="false"
    @cancel="closeModal"
  >
    <a-row gutter="16">
      <!-- 原始图片 -->
      <a-col span="12">
        <h4>原始图片</h4>
        <img :src="picture?.url" :alt="picture?.name" style="max-width: 100%; border-radius: 4px" />
      </a-col>
      <!-- 编辑结果 -->
      <a-col span="12">
        <h4>编辑结果</h4>
        <div v-if="resultImageUrl" style="position: relative">
          <img
            :src="resultImageUrl"
            :alt="`${picture?.name}_edited`"
            style="max-width: 100%; border-radius: 4px"
          />
        </div>
        <div v-else style="height: 200px; display: flex; align-items: center; justify-content: center; border: 1px dashed #d9d9d9; border-radius: 4px">
          编辑结果将显示在这里
        </div>
      </a-col>
    </a-row>

    <!-- 编辑提示词输入框 -->
    <div style="margin: 20px 0">
      <a-form-item label="编辑指令" label-col-span="4" wrapper-col-span="20">
        <a-textarea
          v-model:value="editText"
          placeholder="请输入编辑指令（例如：把图片中的红色衣服换成蓝色、添加蓝天白云背景）"
          rows="4"
          maxlength="500"
          show-count
        />
      </a-form-item>
    </div>

    <!-- 图片尺寸选择（可选） -->
    <div style="margin-bottom: 20px">
      <a-form-item label="输出尺寸" label-col-span="4" wrapper-col-span="20">
        <a-select v-model:value="imageSize" style="width: 200px">
          <a-select-option value="1024*1536">1024×1536（默认）</a-select-option>
          <a-select-option value="1024*1024">1024×1024（正方形）</a-select-option>
          <a-select-option value="1536*1024">1536×1024（横版）</a-select-option>
        </a-select>
      </a-form-item>
    </div>

    <!-- 操作按钮：修改loading状态为isGenerating -->
    <a-flex gap="16" justify="center">
      <a-button
        type="primary"
        :loading="isGenerating"
      ghost
      @click="createTask"
      :disabled="!editText"
      >
      生成编辑图片
      </a-button>
      <a-button
        type="primary"
        v-if="resultImageUrl"
        :loading="uploadLoading"
        @click="handleUpload"
      >
        应用结果
      </a-button>
    </a-flex>
  </a-modal>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { message } from 'ant-design-vue'
// 1. 替换为同步创建编辑任务接口（删除查询接口）
import {
  createPictureEditTaskUsingPost,  // 同步创建接口（原异步接口删除）
  uploadPictureByUrlUsingPost
} from '@/api/pictureController'

interface Props {
  picture?: API.PictureVO
  spaceId?: number
  onSuccess?: (newPicture: API.PictureVO) => void
}

const props = defineProps<Props>()
const emit = defineEmits<{
  close: []
}>()

// 弹窗显隐
const visible = ref(false)
// 编辑提示词
const editText = ref('')
// 输出图片尺寸
const imageSize = ref('1024*1536')
// 编辑结果图片URL
const resultImageUrl = ref<string>()
// 2. 新增生成中状态（替换taskId）
const isGenerating = ref(false)
// 上传加载状态
const uploadLoading = ref<boolean>(false)

/**
 * 打开弹窗
 */
const openModal = () => {
  // 重置状态
  editText.value = ''
  resultImageUrl.value = ''
  isGenerating.value = false  // 重置生成状态
  visible.value = true
}

/**
 * 关闭弹窗
 */
const closeModal = () => {
  visible.value = false
  emit('close')
}

/**
 * 创建编辑任务（同步版本：删除轮询，直接获取图片URL）
 */
const createTask = async () => {
  if (!props.picture?.url) {
    message.warning('请选择有效的原始图片')
    return
  }
  if (!editText.value) {
    message.warning('请输入编辑指令')
    return
  }

  // 标记生成中
  isGenerating.value = true
  try {
    // 调用同步创建接口
    const res = await createPictureEditTaskUsingPost({
      imageUrl: props.picture.url,
      editText: editText.value,
      imageSize: imageSize.value
    })

    if (res.data.code === 0 && res.data.data) {
      message.success('图片编辑成功')
      // 3. 直接从同步响应中提取图片URL
      // 适配后端返回格式：res.data.data.output.choices[0].message.content[0].image
      const content = res.data.data.output?.choices?.[0]?.message?.content
      if (content && content.length > 0) {
        resultImageUrl.value = content[0].image
      } else {
        message.error('编辑结果为空，请重试')
      }
    } else {
      message.error(`编辑失败：${res.data.message || '未知错误'}`)
    }
  } catch (error) {
    console.error('创建编辑任务异常：', error)
    message.error('编辑失败，请稍后重试（AI接口耗时较长，若超时请简化提示词）')
  } finally {
    // 结束生成状态
    isGenerating.value = false
  }
}

/**
 * 上传编辑后的图片（逻辑不变）
 */
const handleUpload = async () => {
  if (!resultImageUrl.value || !props.spaceId) {
    message.warning('缺少上传参数')
    return
  }

  uploadLoading.value = true
  try {
    const params: API.PictureUploadRequest = {
      fileUrl: resultImageUrl.value,
      spaceId: props.spaceId,
      id: props.picture?.id
    }

    const res = await uploadPictureByUrlUsingPost(params)
    if (res.data.code === 0 && res.data.data) {
      message.success('图片上传成功')
      props.onSuccess?.(res.data.data)
      closeModal()
    } else {
      message.error(`图片上传失败：${res.data.message || '未知错误'}`)
    }
  } catch (error) {
    console.error('上传编辑图片失败：', error)
    message.error('图片上传失败，请稍后重试')
  } finally {
    uploadLoading.value = false
  }
}

// 暴露函数给父组件
defineExpose({
  openModal
})
</script>

<style scoped>
.image-ai-edit {
  text-align: left;
}

.image-ai-edit :deep(.ant-form-item) {
  margin-bottom: 8px;
}

.image-ai-edit :deep(.ant-textarea) {
  resize: none;
}
</style>
