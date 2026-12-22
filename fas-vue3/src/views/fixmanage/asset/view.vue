<template>
  <el-drawer title="资产详情" v-model="visible" direction="rtl" size="68%" append-to-body :before-close="handleClose" class="detail-drawer">
    <div v-loading="loading" class="drawer-content">
      <!-- 基本信息 -->
      <h4 class="section-header">基本信息</h4>
      <el-row :gutter="20" class="mb8">
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">资产名称：</label>
            <span class="info-value plaintext">{{ info.assetName }}</span>
          </div>
        </el-col>
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">资产编号：</label>
            <span class="info-value plaintext">{{ info.assetCode }}</span>
          </div>
        </el-col>
      </el-row>
      <el-row :gutter="20" class="mb8">
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">所属机构：</label>
            <span class="info-value plaintext">{{ info.orgName }}</span>
          </div>
        </el-col>
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">位置：</label>
            <span class="info-value plaintext">{{ info.location }}</span>
          </div>
        </el-col>
      </el-row>
      <el-row :gutter="20" class="mb8">
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">资产类别：</label>
            <span class="info-value plaintext">
              <dict-tag :options="fas_asset_category" :value="info.assetCategory" />
            </span>
          </div>
        </el-col>
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">资产类型：</label>
            <span class="info-value plaintext">{{ info.assetType }}</span>
          </div>
        </el-col>
      </el-row>
      <el-row :gutter="20" class="mb8">
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">厂牌型号：</label>
            <span class="info-value plaintext">{{ info.brandModel }}</span>
          </div>
        </el-col>
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">资产状态：</label>
            <span class="info-value plaintext">
              <dict-tag :options="fas_asset_status" :value="info.assetStatus" />
            </span>
          </div>
        </el-col>
      </el-row>
      <el-row :gutter="20" class="mb8">
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">采购日期：</label>
            <span class="info-value plaintext">{{ info.purchaseDate }}</span>
          </div>
        </el-col>
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">采购价格：</label>
            <span class="info-value plaintext">{{ info.purchasePrice }}</span>
          </div>
        </el-col>
      </el-row>
      <el-row :gutter="20" class="mb8">
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">资产原值：</label>
            <span class="info-value plaintext">{{ info.originalValue }}</span>
          </div>
        </el-col>
      </el-row>
      <!-- 资产图片 -->
      <h4 class="section-header">资产图片</h4>
      <el-row :gutter="20" class="mb8">
        <el-col :span="24">
          <div class="image-list" v-if="images.length">
            <el-image
              v-for="(item, index) in images"
              :key="item.imageId || index"
              :src="resolveImageUrl(item.imageUrl)"
              :preview-src-list="previewList"
              :initial-index="index"
              fit="cover"
              preview-teleported
              class="asset-image"
            />
          </div>
          <span class="info-value" v-else>暂无图片</span>
        </el-col>
      </el-row>
      <!-- 其他信息 -->
      <h4 class="section-header">其他信息</h4>
      <el-row :gutter="20" class="mb8">
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">创建者：</label>
            <span class="info-value plaintext">{{ info.createBy }}</span>
          </div>
        </el-col>
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">创建时间：</label>
            <span class="info-value plaintext">{{ info.createTime }}</span>
          </div>
        </el-col>
      </el-row>
      <el-row :gutter="20" class="mb8">
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">更新者：</label>
            <span class="info-value plaintext">{{ info.updateBy }}</span>
          </div>
        </el-col>
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">更新时间：</label>
            <span class="info-value plaintext">{{ info.updateTime }}</span>
          </div>
        </el-col>
      </el-row>
      <el-row :gutter="20" class="mb8">
        <el-col :span="24">
          <div class="info-item full-width">
            <label class="info-label">备注：</label>
            <span class="info-value plaintext">{{ info.remark }}</span>
          </div>
        </el-col>
      </el-row>
    </div>
  </el-drawer>
</template>

<script setup>
import { getAsset } from '@/api/fixmanage/asset'
import { isExternal } from '@/utils/validate'

const baseUrl = import.meta.env.VITE_APP_BASE_API

const visible = ref(false)
const loading = ref(false)
const info = ref({})

const { fas_asset_category, fas_asset_status } = useDict("fas_asset_category", "fas_asset_status")

/** 图片地址拼接访问前缀 */
function resolveImageUrl(url) {
  if (!url) {
    return ""
  }
  if (isExternal(url) || url.indexOf(baseUrl) === 0) {
    return url
  }
  return baseUrl + url
}

const images = computed(() => info.value.images || [])

const previewList = computed(() => images.value.map(item => resolveImageUrl(item.imageUrl)))

const open = async (assetId) => {
  visible.value = true
  loading.value = true
  info.value = {}
  try {
    const res = await getAsset(assetId)
    info.value = res.data || {}
  } catch (error) {
    console.error('获取资产信息失败:', error)
  } finally {
    loading.value = false
  }
}

function handleClose() {
  visible.value = false
}

defineExpose({
  open
})
</script>

<style scoped lang="scss">
.image-list {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  padding: 4px 0;
}

.asset-image {
  width: 110px;
  height: 110px;
  border-radius: 4px;
  border: 1px solid #ebeef5;
  cursor: pointer;
}
</style>
