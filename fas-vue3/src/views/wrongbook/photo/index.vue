<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch">
      <el-form-item label="年级" prop="grade">
        <el-select v-model="queryParams.grade" placeholder="请选择年级" clearable style="width: 160px">
          <el-option v-for="dict in wb_grade" :key="dict.value" :label="dict.label" :value="dict.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="科目" prop="subject">
        <el-select v-model="queryParams.subject" placeholder="请选择科目" clearable style="width: 140px">
          <el-option v-for="dict in allSubjects" :key="dict.value" :label="dict.label" :value="dict.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择状态" clearable style="width: 120px">
          <el-option label="切题成功" value="0" />
          <el-option label="切题失败" value="1" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="photoList">
      <el-table-column label="编号" align="center" prop="photoId" width="80" />
      <el-table-column label="原图" align="center" width="110">
        <template #default="scope">
          <el-image
            v-if="scope.row.imagePath"
            :src="profileUrl(scope.row.imagePath)"
            :preview-src-list="[profileUrl(scope.row.imagePath)]"
            fit="cover"
            class="wb-thumb"
            preview-teleported
          />
          <span v-else>—</span>
        </template>
      </el-table-column>
      <el-table-column label="文件名" align="center" prop="imageName" min-width="160" :show-overflow-tooltip="true" />
      <el-table-column label="年级" align="center" prop="grade" width="110">
        <template #default="scope">
          <dict-tag :options="wb_grade" :value="scope.row.grade" />
        </template>
      </el-table-column>
      <el-table-column label="科目" align="center" prop="subject" width="90">
        <template #default="scope">
          <dict-tag :options="allSubjects" :value="scope.row.subject" />
        </template>
      </el-table-column>
      <el-table-column label="切题数量" align="center" prop="blockCount" width="100" />
      <el-table-column label="状态" align="center" prop="status" width="110">
        <template #default="scope">
          <el-tag :type="scope.row.status === '0' ? 'success' : 'danger'">
            {{ scope.row.status === "0" ? "切题成功" : "切题失败" }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="创建人" align="center" prop="createBy" width="110" />
      <el-table-column label="创建时间" align="center" prop="createTime" width="160" />
      <el-table-column label="操作" align="center" width="120" fixed="right" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button link type="primary" icon="View" @click="handleView(scope.row)" v-hasPermi="['wb:photo:query']">查看题块</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total > 0"
      :total="total"
      v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- 拍照记录详情抽屉 -->
    <el-drawer title="拍照切题详情" v-model="detailOpen" direction="rtl" size="72%" append-to-body>
      <div v-loading="detailLoading" class="wb-detail">
        <el-row :gutter="20">
          <el-col :span="10">
            <div class="wb-image-title">试卷原图</div>
            <el-image
              v-if="detail.imagePath"
              :src="profileUrl(detail.imagePath)"
              :preview-src-list="[profileUrl(detail.imagePath)]"
              fit="contain"
              class="wb-image"
              preview-teleported
            />
            <div v-else class="wb-image-empty">暂无原图</div>
          </el-col>
          <el-col :span="14">
            <el-descriptions :column="1" border>
              <el-descriptions-item label="记录编号">{{ detail.photoId }}</el-descriptions-item>
              <el-descriptions-item label="文件名">{{ detail.imageName || "—" }}</el-descriptions-item>
              <el-descriptions-item label="年级">
                <dict-tag :options="wb_grade" :value="detail.grade" />
              </el-descriptions-item>
              <el-descriptions-item label="科目">
                <dict-tag :options="allSubjects" :value="detail.subject" />
              </el-descriptions-item>
              <el-descriptions-item label="切题数量">{{ detail.blockCount || 0 }}</el-descriptions-item>
              <el-descriptions-item label="状态">
                <el-tag :type="detail.status === '0' ? 'success' : 'danger'">
                  {{ detail.status === "0" ? "切题成功" : "切题失败" }}
                </el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="创建人">{{ detail.createBy || "—" }}</el-descriptions-item>
              <el-descriptions-item label="创建时间">{{ detail.createTime || "—" }}</el-descriptions-item>
            </el-descriptions>
          </el-col>
        </el-row>

        <el-tabs v-model="activeTab" class="wb-tabs">
          <el-tab-pane label="切题题块" name="blocks">
            <div v-if="blocks.length" class="wb-block-list">
              <div v-for="block in blocks" :key="block.questionId" class="wb-block-card">
                <div class="wb-block-head">第 {{ block.index }} 题</div>
                <el-image
                  v-if="block.imagePath"
                  :src="profileUrl(block.imagePath)"
                  :preview-src-list="blockImages"
                  fit="contain"
                  class="wb-block-image"
                  preview-teleported
                />
                <div class="wb-block-text">{{ block.text || "—" }}</div>
              </div>
            </div>
            <el-empty v-else description="该拍照记录暂未生成错题题块" :image-size="80" />
          </el-tab-pane>
          <el-tab-pane label="识别文本" name="lines">
            <div v-if="ocrLines.length" class="wb-line-list">
              <div v-for="(line, index) in ocrLines" :key="index" class="wb-line-item">
                <span class="wb-line-index">{{ index + 1 }}</span>
                <span>{{ line }}</span>
              </div>
            </div>
            <el-empty v-else description="暂无识别文本" :image-size="80" />
          </el-tab-pane>
        </el-tabs>
      </div>
    </el-drawer>
  </div>
</template>

<script setup name="WbPhoto">
import { listPhoto, getPhoto } from "@/api/wrongbook/photo"
import { listQuestion } from "@/api/wrongbook/question"
import { profileUrl, useWbSubjects } from "@/utils/wrongbook"

const { proxy } = getCurrentInstance()
const { wb_grade } = useDict("wb_grade")
const { allSubjects } = useWbSubjects()

const photoList = ref([])
const loading = ref(true)
const showSearch = ref(true)
const total = ref(0)
const detailOpen = ref(false)
const detailLoading = ref(false)
const detail = ref({})
const blocks = ref([])
const ocrLines = ref([])
const activeTab = ref("blocks")

const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  grade: undefined,
  subject: undefined,
  status: undefined
})

const blockImages = computed(() => blocks.value.filter(item => item.imagePath).map(item => profileUrl(item.imagePath)))

/** 查询拍照切题记录列表 */
function getList() {
  loading.value = true
  listPhoto(queryParams.value).then(response => {
    photoList.value = response.rows
    total.value = response.total
    loading.value = false
  })
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  proxy.resetForm("queryRef")
  handleQuery()
}

/** 查看题块与识别文本 */
function handleView(row) {
  detail.value = {}
  blocks.value = []
  ocrLines.value = []
  activeTab.value = "blocks"
  detailOpen.value = true
  detailLoading.value = true
  getPhoto(row.photoId).then(response => {
    detail.value = response.data
    ocrLines.value = parseOcrLines(response.data.ocrResult)
    loadBlocks(row.photoId)
  }).catch(() => {
    detailLoading.value = false
  })
}

/** 加载该次拍照切出的错题题块 */
function loadBlocks(photoId) {
  if (!proxy.$auth.hasPermi("wb:question:list")) {
    detailLoading.value = false
    return
  }
  listQuestion({ photoId: photoId, pageNum: 1, pageSize: 200 }).then(response => {
    // 同一次切题的错题按生成顺序排列，对应原图从上到下的题块
    const rows = [...response.rows].sort((a, b) => a.questionId - b.questionId)
    blocks.value = rows.map((item, index) => ({
      index: index + 1,
      questionId: item.questionId,
      text: item.content,
      imagePath: item.originalImage
    }))
    detailLoading.value = false
  }).catch(() => {
    detailLoading.value = false
  })
}

/** 从OCR原始返回中提取识别文本行 */
function parseOcrLines(ocrResult) {
  if (!ocrResult) {
    return []
  }
  try {
    const json = JSON.parse(ocrResult)
    const lines = []
    const pushWord = (word) => {
      const text = word && (word.word || word.text)
      if (text) {
        lines.push(text)
      }
    }
    if (Array.isArray(json.results)) {
      json.results.forEach(item => {
        if (Array.isArray(item.words)) {
          item.words.forEach(pushWord)
        } else if (item.words) {
          pushWord(item.words)
        } else {
          pushWord(item)
        }
      })
    }
    if (!lines.length && Array.isArray(json.words_result)) {
      json.words_result.forEach(item => lines.push(item.words))
    }
    return lines.filter(line => !!line)
  } catch (e) {
    return []
  }
}

getList()
</script>

<style scoped>
.wb-thumb {
  width: 60px;
  height: 60px;
  border-radius: 4px;
  border: 1px solid var(--el-border-color);
}
.wb-detail {
  padding: 0 8px;
}
.wb-image-title {
  color: var(--el-text-color-secondary);
  font-size: 12px;
  margin-bottom: 6px;
}
.wb-image {
  width: 100%;
  height: 340px;
  border: 1px solid var(--el-border-color);
  border-radius: 4px;
  background-color: var(--el-fill-color-lighter);
}
.wb-image-empty {
  height: 340px;
  border: 1px dashed var(--el-border-color);
  border-radius: 4px;
  color: var(--el-text-color-placeholder);
  display: flex;
  align-items: center;
  justify-content: center;
}
.wb-tabs {
  margin-top: 16px;
}
.wb-block-list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 16px;
}
.wb-block-card {
  border: 1px solid var(--el-border-color);
  border-radius: 4px;
  padding: 12px;
}
.wb-block-head {
  font-weight: 600;
  margin-bottom: 8px;
}
.wb-block-image {
  width: 100%;
  height: 160px;
  background-color: var(--el-fill-color-lighter);
}
.wb-block-text {
  margin-top: 8px;
  white-space: pre-wrap;
  line-height: 1.6;
}
.wb-line-list {
  border: 1px solid var(--el-border-color);
  border-radius: 4px;
}
.wb-line-item {
  display: flex;
  gap: 10px;
  padding: 8px 12px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}
.wb-line-item:last-child {
  border-bottom: none;
}
.wb-line-index {
  color: var(--el-text-color-secondary);
  min-width: 24px;
}
</style>
