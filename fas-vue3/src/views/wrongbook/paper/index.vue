<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch">
      <el-form-item label="标题" prop="title">
        <el-input
          v-model="queryParams.title"
          placeholder="请输入试卷标题"
          clearable
          style="width: 200px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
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
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="Plus" @click="handleCompose" v-hasPermi="['wb:paper:add']">组卷</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="Delete"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['wb:paper:remove']"
        >删除</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="paperList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="编号" align="center" prop="paperId" width="80" />
      <el-table-column label="试卷标题" align="left" prop="title" min-width="220" :show-overflow-tooltip="true" />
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
      <el-table-column label="附答案" align="center" prop="includeAnswer" width="90">
        <template #default="scope">
          <el-tag :type="scope.row.includeAnswer === '1' ? 'success' : 'info'">
            {{ scope.row.includeAnswer === "1" ? "是" : "否" }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="题目数" align="center" prop="questionCount" width="90" />
      <el-table-column label="总分" align="center" prop="totalScore" width="90" />
      <el-table-column label="创建人" align="center" prop="createBy" width="110" />
      <el-table-column label="创建时间" align="center" prop="createTime" width="160" />
      <el-table-column label="操作" align="center" width="250" fixed="right" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button link type="primary" icon="View" @click="handleView(scope.row)" v-hasPermi="['wb:paper:query']">详情</el-button>
          <el-button link type="primary" icon="Download" @click="handleDownload(scope.row, 'pdf')" v-hasPermi="['wb:paper:download']">PDF</el-button>
          <el-button link type="primary" icon="Download" @click="handleDownload(scope.row, 'word')" v-hasPermi="['wb:paper:download']">Word</el-button>
          <el-button link type="danger" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['wb:paper:remove']">删除</el-button>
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

    <!-- 试卷详情抽屉 -->
    <el-drawer title="试卷详情" v-model="detailOpen" direction="rtl" size="72%" append-to-body>
      <div v-loading="detailLoading" class="wb-detail">
        <el-descriptions :column="2" border class="mb8">
          <el-descriptions-item label="试卷标题">{{ detail.title }}</el-descriptions-item>
          <el-descriptions-item label="年级">
            <dict-tag :options="wb_grade" :value="detail.grade" />
          </el-descriptions-item>
          <el-descriptions-item label="科目">
            <dict-tag :options="allSubjects" :value="detail.subject" />
          </el-descriptions-item>
          <el-descriptions-item label="是否附答案">{{ detail.includeAnswer === "1" ? "是" : "否" }}</el-descriptions-item>
          <el-descriptions-item v-if="detail.questionGap !== undefined && detail.questionGap !== null" label="题间空白">{{ detail.questionGap }} 毫米</el-descriptions-item>
          <el-descriptions-item label="题目数量">{{ detail.questionCount }}</el-descriptions-item>
          <el-descriptions-item label="试卷总分">{{ detail.totalScore }}</el-descriptions-item>
          <el-descriptions-item label="创建人">{{ detail.createBy || "—" }}</el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ detail.createTime || "—" }}</el-descriptions-item>
          <el-descriptions-item label="备注" :span="2">{{ detail.remark || "—" }}</el-descriptions-item>
        </el-descriptions>

        <div class="wb-detail-actions mb8">
          <el-button type="primary" plain icon="Download" @click="handleDownload(detail, 'pdf')" v-hasPermi="['wb:paper:download']">下载 PDF</el-button>
          <el-button type="success" plain icon="Download" @click="handleDownload(detail, 'word')" v-hasPermi="['wb:paper:download']">下载 Word</el-button>
        </div>

        <el-table :data="detail.questions || []" border>
          <el-table-column label="序号" align="center" prop="sortNo" width="70" />
          <el-table-column label="题干" align="left" min-width="300">
            <template #default="scope">
              <span class="wb-question-text">{{ (scope.row.question && scope.row.question.content) || "—" }}</span>
            </template>
          </el-table-column>
          <el-table-column label="题型" align="center" width="100">
            <template #default="scope">
              <dict-tag :options="wb_question_type" :value="scope.row.question && scope.row.question.questionType" />
            </template>
          </el-table-column>
          <el-table-column label="难度" align="center" width="90">
            <template #default="scope">
              <dict-tag :options="wb_question_difficulty" :value="scope.row.question && scope.row.question.difficulty" />
            </template>
          </el-table-column>
          <el-table-column label="分值" align="center" prop="score" width="90" />
          <el-table-column label="间距(毫米)" align="center" width="110">
            <template #default="scope">{{ rowGap(scope.row) }}</template>
          </el-table-column>
        </el-table>
      </div>
    </el-drawer>

    <!-- 组卷抽屉 -->
    <compose-drawer ref="composeRef" @success="getList" />
  </div>
</template>

<script setup name="WbPaper">
import { listPaper, getPaper, delPaper } from "@/api/wrongbook/paper"
import { downloadPaperFile, useWbSubjects } from "@/utils/wrongbook"
import ComposeDrawer from "./compose.vue"

const { proxy } = getCurrentInstance()
const { wb_grade, wb_question_type, wb_question_difficulty } = useDict(
  "wb_grade",
  "wb_question_type",
  "wb_question_difficulty"
)
const { allSubjects } = useWbSubjects()

const paperList = ref([])
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const multiple = ref(true)
const total = ref(0)
const detailOpen = ref(false)
const detailLoading = ref(false)
const detail = ref({})
const composeRef = ref()

const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  title: undefined,
  grade: undefined,
  subject: undefined
})

/** 查询试卷列表 */
function getList() {
  loading.value = true
  listPaper(queryParams.value).then(response => {
    paperList.value = response.rows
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

/** 多选框选中数据 */
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.paperId)
  multiple.value = !selection.length
}

/** 打开组卷抽屉 */
function handleCompose() {
  composeRef.value.open()
}

/** 查看试卷详情 */
function handleView(row) {
  detail.value = {}
  detailOpen.value = true
  detailLoading.value = true
  getPaper(row.paperId).then(response => {
    detail.value = response.data
    detailLoading.value = false
  }).catch(() => {
    detailLoading.value = false
  })
}

/** 每题的题间空白：该题单独设置优先，否则取试卷全局值 */
function rowGap(row) {
  if (row.gap !== undefined && row.gap !== null) {
    return row.gap
  }
  if (detail.value.questionGap !== undefined && detail.value.questionGap !== null) {
    return detail.value.questionGap
  }
  return "—"
}

/** 下载试卷文件 */
function handleDownload(row, format) {
  if (!row.paperId) {
    return
  }
  downloadPaperFile(row.paperId, format)
}

/** 删除按钮操作 */
function handleDelete(row) {
  const paperIds = row.paperId || ids.value
  proxy.$modal.confirm('是否确认删除试卷编号为"' + paperIds + '"的数据项？').then(function() {
    return delPaper(paperIds)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {})
}

getList()
</script>

<style scoped>
.wb-detail {
  padding: 0 8px;
}
.wb-detail-actions {
  display: flex;
  gap: 10px;
}
.wb-question-text {
  white-space: pre-wrap;
}
</style>
