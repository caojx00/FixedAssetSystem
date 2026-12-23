<template>
  <el-drawer title="错题组卷" v-model="visible" direction="rtl" size="1200px" append-to-body :before-close="handleClose">
    <div class="compose-body">
      <!-- 1、筛选错题 -->
      <el-form :model="queryParams" :inline="true">
        <el-form-item label="年级">
          <el-select
            v-model="queryParams.grade"
            placeholder="全部"
            clearable
            style="width: 150px"
            @change="handleQueryGradeChange"
          >
            <el-option v-for="dict in wb_grade" :key="dict.value" :label="dict.label" :value="dict.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="科目">
          <el-select v-model="queryParams.subject" placeholder="全部" clearable style="width: 130px">
            <el-option v-for="dict in querySubjectOptions" :key="dict.value" :label="dict.label" :value="dict.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="题型">
          <el-select v-model="queryParams.questionType" placeholder="全部" clearable style="width: 130px">
            <el-option v-for="dict in wb_question_type" :key="dict.value" :label="dict.label" :value="dict.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="难度">
          <el-select v-model="queryParams.difficulty" placeholder="全部" clearable style="width: 120px">
            <el-option v-for="dict in wb_question_difficulty" :key="dict.value" :label="dict.label" :value="dict.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键字">
          <el-input
            v-model="queryParams.keyword"
            placeholder="题干、答案、解析"
            clearable
            style="width: 200px"
            @keyup.enter="handleQuery"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
          <el-button icon="Refresh" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table
        ref="questionTable"
        v-loading="loading"
        :data="questionList"
        row-key="questionId"
        height="240"
        border
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" reserve-selection width="45" align="center" />
        <el-table-column label="编号" align="center" prop="questionId" width="80" />
        <el-table-column label="题干" align="left" prop="content" min-width="300" :show-overflow-tooltip="true" />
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
        <el-table-column label="题型" align="center" prop="questionType" width="100">
          <template #default="scope">
            <dict-tag :options="wb_question_type" :value="scope.row.questionType" />
          </template>
        </el-table-column>
        <el-table-column label="难度" align="center" prop="difficulty" width="90">
          <template #default="scope">
            <dict-tag :options="wb_question_difficulty" :value="scope.row.difficulty" />
          </template>
        </el-table-column>
      </el-table>

      <pagination
        v-show="total > 0"
        :total="total"
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        @pagination="getQuestionList"
      />

      <!-- 2、已选题目与顺序 -->
      <div class="compose-selected-head">
        <span class="compose-title">已选题目（{{ selected.length }} 题，合计 {{ totalScore }} 分）</span>
        <span class="compose-selected-hint">可拖拽调整顺序，右侧依次为分值与间距（毫米，留空跟随全局）</span>
        <el-button link type="danger" :disabled="!selected.length" @click="clearSelected">清空已选</el-button>
      </div>
      <div class="compose-selected-wrap">
        <draggable
          v-if="selected.length"
          v-model="selected"
          item-key="questionId"
          handle=".drag-handle"
          :animation="200"
          class="compose-selected-list"
        >
          <template #item="{ element, index }">
            <div class="compose-selected-item">
              <el-icon class="drag-handle"><Rank /></el-icon>
              <span class="compose-order">{{ index + 1 }}</span>
              <span class="compose-content">{{ element.content }}</span>
              <el-input-number
                v-model="element.score"
                :min="1"
                :max="100"
                :precision="0"
                size="small"
                controls-position="right"
                style="width: 110px"
              />
              <el-input-number
                v-model="element.gap"
                :min="0"
                :max="100"
                :precision="0"
                :step="1"
                size="small"
                controls-position="right"
                :placeholder="'跟随全局（' + questionGap + ' 毫米）'"
                style="width: 180px"
              />
              <el-button link type="danger" icon="Delete" @click="removeSelected(element)">移除</el-button>
            </div>
          </template>
        </draggable>
        <el-empty v-else description="请在上方列表勾选错题" :image-size="60" />
      </div>

      <!-- 3、试卷设置 -->
      <el-divider content-position="left">试卷设置</el-divider>
      <el-form :model="paperForm" :rules="paperRules" ref="paperRef" label-width="90px" class="compose-paper-form">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="试卷标题" prop="title">
              <el-input v-model="paperForm.title" placeholder="为空时按年级+科目自动生成" maxlength="128" show-word-limit />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否附答案" prop="includeAnswer">
              <el-radio-group v-model="paperForm.includeAnswer">
                <el-radio value="1">附答案</el-radio>
                <el-radio value="0">不附答案</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="年级" prop="grade">
              <el-select v-model="paperForm.grade" placeholder="请选择年级" style="width: 100%" @change="handlePaperGradeChange">
                <el-option v-for="dict in wb_grade" :key="dict.value" :label="dict.label" :value="dict.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="科目" prop="subject">
              <el-select v-model="paperForm.subject" placeholder="请选择科目" style="width: 100%">
                <el-option v-for="dict in paperSubjectOptions" :key="dict.value" :label="dict.label" :value="dict.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="题间空白" prop="gapPreset">
              <el-select v-model="paperForm.gapPreset" placeholder="请选择题间空白" style="width: 100%">
                <el-option label="无（0 毫米）" value="0" />
                <el-option label="小（10 毫米）" value="10" />
                <el-option label="中（20 毫米）" value="20" />
                <el-option label="大（30 毫米）" value="30" />
                <el-option label="自定义" value="custom" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12" v-if="paperForm.gapPreset === 'custom'">
            <el-form-item label="自定义空白" prop="customGap">
              <el-input-number
                v-model="paperForm.customGap"
                :min="0"
                :max="100"
                :precision="0"
                :step="1"
                controls-position="right"
                placeholder="0-100 毫米"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="备注" prop="remark">
              <el-input v-model="paperForm.remark" type="textarea" :rows="2" placeholder="请输入备注" maxlength="500" show-word-limit />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>

      <!-- 4、生成结果 -->
      <el-alert v-if="generated" type="success" :closable="false" class="compose-result">
        <div class="compose-result-title">试卷已生成：{{ generated.title }}（{{ generated.questionCount }} 题 / {{ generated.totalScore }} 分）</div>
        <div class="compose-result-actions">
          <el-button type="primary" plain icon="Download" @click="handleDownload('pdf')" v-hasPermi="['wb:paper:download']">下载 PDF</el-button>
          <el-button type="success" plain icon="Download" @click="handleDownload('word')" v-hasPermi="['wb:paper:download']">下载 Word</el-button>
        </div>
      </el-alert>
    </div>

    <template #footer>
      <div class="dialog-footer compose-footer">
        <span class="compose-tip">试卷按去手写图片排版，题间空白用于学生作答。</span>
        <span>
          <el-button type="primary" :loading="generating" @click="handleGenerate" v-hasPermi="['wb:paper:add']">生成试卷</el-button>
          <el-button @click="handleClose">关 闭</el-button>
        </span>
      </div>
    </template>
  </el-drawer>
</template>

<script setup name="WbPaperCompose">
import draggable from "vuedraggable/dist/vuedraggable.common"
import { listQuestion } from "@/api/wrongbook/question"
import { generatePaper } from "@/api/wrongbook/paper"
import { downloadPaperFile, useWbSubjects } from "@/utils/wrongbook"

const { proxy } = getCurrentInstance()
const emit = defineEmits(["success"])
const { wb_grade, wb_question_type, wb_question_difficulty } = useDict(
  "wb_grade",
  "wb_question_type",
  "wb_question_difficulty"
)
const { allSubjects, subjectOptions } = useWbSubjects()

const visible = ref(false)
const loading = ref(false)
const questionList = ref([])
const total = ref(0)
const selected = ref([])
const generating = ref(false)
const generated = ref(null)
const questionTable = ref()

const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  grade: undefined,
  subject: undefined,
  questionType: undefined,
  difficulty: undefined,
  keyword: undefined
})

const paperForm = ref({
  title: "",
  grade: undefined,
  subject: undefined,
  includeAnswer: "0",
  gapPreset: "10",
  customGap: 10,
  remark: ""
})

const paperRules = {
  grade: [{ required: true, message: "试卷年级不能为空", trigger: "change" }],
  subject: [{ required: true, message: "试卷科目不能为空", trigger: "change" }]
}

/** 题间空白（毫米），自定义时取输入值并取整 */
const questionGap = computed(() => {
  const value = paperForm.value.gapPreset === "custom" ? paperForm.value.customGap : paperForm.value.gapPreset
  return Math.round(Number(value) || 0)
})

/** 筛选科目：随筛选年级学段变化，年级为空时展示全部九科 */
const querySubjectOptions = computed(() => subjectOptions(queryParams.value.grade))

/** 试卷科目：随试卷年级学段变化 */
const paperSubjectOptions = computed(() => subjectOptions(paperForm.value.grade))

/** 切换筛选年级时校正已选科目 */
function handleQueryGradeChange(grade) {
  const options = subjectOptions(grade)
  if (queryParams.value.subject && !options.some(item => item.value === queryParams.value.subject)) {
    queryParams.value.subject = undefined
  }
}

/** 切换试卷年级时清空不在新学段科目集合中的选项 */
function handlePaperGradeChange() {
  const options = subjectOptions(paperForm.value.grade)
  if (paperForm.value.subject && !options.some(item => item.value === paperForm.value.subject)) {
    paperForm.value.subject = undefined
  }
}

const totalScore = computed(() => selected.value.reduce((sum, item) => sum + (Number(item.score) || 0), 0))

/** 打开组卷抽屉 */
function open() {
  visible.value = true
  generated.value = null
  selected.value = []
  queryParams.value = {
    pageNum: 1,
    pageSize: 10,
    grade: undefined,
    subject: undefined,
    questionType: undefined,
    difficulty: undefined,
    keyword: undefined
  }
  paperForm.value = {
    title: "",
    grade: undefined,
    subject: undefined,
    includeAnswer: "0",
    gapPreset: "10",
    customGap: 10,
    remark: ""
  }
  nextTick(() => {
    if (questionTable.value) {
      questionTable.value.clearSelection()
    }
    getQuestionList()
  })
}

/** 关闭抽屉 */
function handleClose() {
  visible.value = false
}

/** 查询可选错题 */
function getQuestionList() {
  loading.value = true
  listQuestion(queryParams.value).then(response => {
    questionList.value = response.rows
    total.value = response.total
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getQuestionList()
}

/** 重置按钮操作 */
function resetQuery() {
  queryParams.value = {
    pageNum: 1,
    pageSize: queryParams.value.pageSize,
    grade: undefined,
    subject: undefined,
    questionType: undefined,
    difficulty: undefined,
    keyword: undefined
  }
  getQuestionList()
}

/** 勾选变化时同步已选题目，保留已设置的分值与顺序 */
function handleSelectionChange(rows) {
  const rowIds = rows.map(item => item.questionId)
  selected.value = selected.value.filter(item => rowIds.includes(item.questionId))
  rows.forEach(row => {
    if (!selected.value.some(item => item.questionId === row.questionId)) {
      selected.value.push({
        questionId: row.questionId,
        content: row.content,
        questionType: row.questionType,
        difficulty: row.difficulty,
        score: 5,
        gap: null
      })
    }
  })
}

/** 移除已选题目 */
function removeSelected(item) {
  selected.value = selected.value.filter(row => row.questionId !== item.questionId)
  const row = questionList.value.find(row => row.questionId === item.questionId)
  if (row && questionTable.value) {
    questionTable.value.toggleRowSelection(row, false)
  }
}

/** 清空已选题目 */
function clearSelected() {
  selected.value = []
  if (questionTable.value) {
    questionTable.value.clearSelection()
  }
}

/** 生成试卷 */
function handleGenerate() {
  if (!selected.value.length) {
    proxy.$modal.msgWarning("请先勾选要组卷的错题")
    return
  }
  if (paperForm.value.gapPreset === "custom" && (paperForm.value.customGap === undefined || paperForm.value.customGap === null)) {
    proxy.$modal.msgWarning("请输入 0-100 之间的自定义题间空白")
    return
  }
  proxy.$refs["paperRef"].validate(valid => {
    if (!valid) {
      return
    }
    generating.value = true
    const payload = {
      title: paperForm.value.title || undefined,
      grade: paperForm.value.grade,
      subject: paperForm.value.subject,
      includeAnswer: paperForm.value.includeAnswer,
      questionGap: questionGap.value,
      remark: paperForm.value.remark || undefined,
      questions: selected.value.map((item, index) => ({
        questionId: item.questionId,
        sortNo: index + 1,
        score: item.score,
        gap: item.gap === null || item.gap === undefined ? undefined : item.gap
      }))
    }
    generatePaper(payload).then(response => {
      generated.value = response.data
      proxy.$modal.msgSuccess("组卷成功")
      emit("success")
    }).catch(() => {}).finally(() => {
      generating.value = false
    })
  })
}

/** 下载生成的试卷 */
function handleDownload(format) {
  if (!generated.value) {
    return
  }
  downloadPaperFile(generated.value.paperId, format)
}

defineExpose({ open })
</script>

<style scoped>
.compose-body {
  padding: 0 8px;
}
.compose-selected-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 16px 0 8px;
}
.compose-title {
  font-weight: 600;
}
.compose-selected-hint {
  color: var(--el-text-color-secondary);
  font-size: 12px;
  flex: 1;
  margin-left: 12px;
}
.compose-selected-wrap {
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 4px;
  padding: 8px;
  min-height: 80px;
}
.compose-selected-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.compose-selected-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 8px;
  border-radius: 4px;
  background-color: var(--el-fill-color-lighter);
}
.drag-handle {
  cursor: move;
  color: var(--el-text-color-secondary);
}
.compose-order {
  min-width: 28px;
  height: 22px;
  line-height: 22px;
  text-align: center;
  border-radius: 11px;
  background-color: var(--el-color-primary);
  color: #fff;
  font-size: 12px;
}
.compose-content {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.compose-paper-form {
  margin-top: 4px;
}
.compose-result {
  margin-top: 12px;
}
.compose-result-title {
  font-weight: 600;
}
.compose-result-actions {
  margin-top: 8px;
}
.compose-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.compose-tip {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}
</style>
