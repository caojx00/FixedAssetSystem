<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch">
      <el-form-item label="年级" prop="grade">
        <el-select
          v-model="queryParams.grade"
          placeholder="请选择年级"
          clearable
          style="width: 160px"
          @change="handleQueryGradeChange"
        >
          <el-option v-for="dict in wb_grade" :key="dict.value" :label="dict.label" :value="dict.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="科目" prop="subject">
        <el-select v-model="queryParams.subject" placeholder="请选择科目" clearable style="width: 140px">
          <el-option v-for="dict in querySubjectOptions" :key="dict.value" :label="dict.label" :value="dict.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="关键字" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          placeholder="题干、答案、解析"
          clearable
          style="width: 220px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="Delete"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['wb:question:remove']"
        >删除</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="questionList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="编号" align="center" prop="questionId" width="80" />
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
      <el-table-column label="题干" align="left" prop="content" min-width="280" :show-overflow-tooltip="true" />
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
      <el-table-column label="状态" align="center" prop="status" width="95">
        <template #default="scope">
          <dict-tag :options="wb_question_status" :value="scope.row.status" />
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="160" />
      <el-table-column label="操作" align="center" width="200" fixed="right" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button link type="primary" icon="View" @click="handleView(scope.row)" v-hasPermi="['wb:question:query']">查看</el-button>
          <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['wb:question:edit']">编辑</el-button>
          <el-button link type="danger" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['wb:question:remove']">删除</el-button>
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

    <!-- 错题详情抽屉 -->
    <el-drawer title="错题详情" v-model="detailOpen" direction="rtl" size="72%" append-to-body>
      <div v-loading="detailLoading" class="wb-detail">
        <el-row :gutter="20" class="mb8">
          <el-col :span="6">
            <div class="wb-label">年级</div>
            <dict-tag :options="wb_grade" :value="detail.grade" />
          </el-col>
          <el-col :span="6">
            <div class="wb-label">科目</div>
            <dict-tag :options="allSubjects" :value="detail.subject" />
          </el-col>
          <el-col :span="6">
            <div class="wb-label">题型</div>
            <dict-tag :options="wb_question_type" :value="detail.questionType" />
          </el-col>
          <el-col :span="6">
            <div class="wb-label">难度</div>
            <dict-tag :options="wb_question_difficulty" :value="detail.difficulty" />
          </el-col>
        </el-row>
        <el-row :gutter="20" class="mb8">
          <el-col :span="6">
            <div class="wb-label">掌握状态</div>
            <dict-tag :options="wb_question_status" :value="detail.status" />
          </el-col>
          <el-col :span="6">
            <div class="wb-label">来源拍照记录</div>
            <span>{{ detail.photoId || "—" }}</span>
          </el-col>
          <el-col :span="6">
            <div class="wb-label">创建时间</div>
            <span>{{ detail.createTime || "—" }}</span>
          </el-col>
          <el-col :span="6">
            <div class="wb-label">更新时间</div>
            <span>{{ detail.updateTime || "—" }}</span>
          </el-col>
        </el-row>

        <el-row :gutter="20" class="mb8">
          <el-col :span="12">
            <div class="wb-image-title">带笔迹原图</div>
            <el-image
              v-if="detail.originalImage"
              :src="profileUrl(detail.originalImage)"
              :preview-src-list="[profileUrl(detail.originalImage)]"
              :initial-index="0"
              fit="contain"
              class="wb-image"
              preview-teleported
            />
            <div v-else class="wb-image-empty">暂无带笔迹原图</div>
          </el-col>
          <el-col :span="12">
            <div class="wb-image-title">去手写图</div>
            <el-image
              v-if="detail.cleanImage"
              :src="profileUrl(detail.cleanImage)"
              :preview-src-list="[profileUrl(detail.cleanImage)]"
              :initial-index="0"
              fit="contain"
              class="wb-image"
              preview-teleported
            />
            <div v-else class="wb-image-empty">暂无去手写图</div>
          </el-col>
        </el-row>

        <div class="wb-section">
          <div class="wb-label">题干</div>
          <div class="wb-text">{{ detail.content || "—" }}</div>
        </div>
        <div class="wb-section">
          <div class="wb-label">答案</div>
          <div class="wb-text">{{ detail.answer || "—" }}</div>
        </div>
        <div class="wb-section">
          <div class="wb-label">解析</div>
          <div class="wb-text">{{ detail.analysis || "—" }}</div>
        </div>
      </div>
    </el-drawer>

    <!-- 修改错题对话框 -->
    <el-dialog title="修改错题" v-model="open" width="720px" append-to-body>
      <el-form ref="questionRef" :model="form" :rules="rules" label-width="90px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="年级" prop="grade">
              <el-select v-model="form.grade" placeholder="请选择年级" style="width: 100%" @change="handleFormGradeChange">
                <el-option v-for="dict in wb_grade" :key="dict.value" :label="dict.label" :value="dict.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="科目" prop="subject">
              <el-select v-model="form.subject" placeholder="请选择科目" style="width: 100%">
                <el-option v-for="dict in formSubjectOptions" :key="dict.value" :label="dict.label" :value="dict.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="题型" prop="questionType">
              <el-select v-model="form.questionType" placeholder="请选择题型" clearable style="width: 100%">
                <el-option v-for="dict in wb_question_type" :key="dict.value" :label="dict.label" :value="dict.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="难度" prop="difficulty">
              <el-select v-model="form.difficulty" placeholder="请选择难度" clearable style="width: 100%">
                <el-option v-for="dict in wb_question_difficulty" :key="dict.value" :label="dict.label" :value="dict.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="掌握状态" prop="status">
              <el-select v-model="form.status" placeholder="请选择掌握状态" style="width: 100%">
                <el-option v-for="dict in wb_question_status" :key="dict.value" :label="dict.label" :value="dict.value" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="题干" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="5" placeholder="请输入题干" />
        </el-form-item>
        <el-form-item label="答案" prop="answer">
          <el-input v-model="form.answer" type="textarea" :rows="3" placeholder="请输入答案" />
        </el-form-item>
        <el-form-item label="解析" prop="analysis">
          <el-input v-model="form.analysis" type="textarea" :rows="3" placeholder="请输入解析" />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="请输入备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="open = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="WbQuestion">
import { listQuestion, getQuestion, updateQuestion, delQuestion } from "@/api/wrongbook/question"
import { profileUrl, useWbSubjects } from "@/utils/wrongbook"

const { proxy } = getCurrentInstance()
const { wb_grade, wb_question_type, wb_question_difficulty, wb_question_status } = useDict(
  "wb_grade",
  "wb_question_type",
  "wb_question_difficulty",
  "wb_question_status"
)
const { allSubjects, subjectOptions } = useWbSubjects()

const questionList = ref([])
const open = ref(false)
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const multiple = ref(true)
const total = ref(0)
const detailOpen = ref(false)
const detailLoading = ref(false)
const detail = ref({})

const data = reactive({
  form: {},
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    grade: undefined,
    subject: undefined,
    keyword: undefined
  },
  rules: {
    grade: [{ required: true, message: "年级不能为空", trigger: "change" }],
    subject: [{ required: true, message: "科目不能为空", trigger: "change" }],
    content: [{ required: true, message: "题干不能为空", trigger: "blur" }]
  }
})

const { queryParams, form, rules } = toRefs(data)

/** 筛选科目：随年级学段变化，年级为空时展示全部九科 */
const querySubjectOptions = computed(() => subjectOptions(queryParams.value.grade))

/** 表单科目：随表单年级学段变化 */
const formSubjectOptions = computed(() => subjectOptions(form.value.grade))

/** 切换筛选年级时校正已选科目 */
function handleQueryGradeChange(grade) {
  const options = subjectOptions(grade)
  if (queryParams.value.subject && !options.some(item => item.value === queryParams.value.subject)) {
    queryParams.value.subject = undefined
  }
}

/** 切换表单年级时清空不在新学段科目集合中的选项 */
function handleFormGradeChange() {
  const options = subjectOptions(form.value.grade)
  if (form.value.subject && !options.some(item => item.value === form.value.subject)) {
    form.value.subject = undefined
  }
}

/** 查询错题列表 */
function getList() {
  loading.value = true
  listQuestion(queryParams.value).then(response => {
    questionList.value = response.rows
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
  ids.value = selection.map(item => item.questionId)
  multiple.value = !selection.length
}

/** 查看错题详情 */
function handleView(row) {
  detail.value = {}
  detailOpen.value = true
  detailLoading.value = true
  getQuestion(row.questionId).then(response => {
    detail.value = response.data
    detailLoading.value = false
  }).catch(() => {
    detailLoading.value = false
  })
}

/** 修改按钮操作 */
function handleUpdate(row) {
  getQuestion(row.questionId).then(response => {
    form.value = response.data
    open.value = true
  })
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["questionRef"].validate(valid => {
    if (valid) {
      updateQuestion(form.value).then(() => {
        proxy.$modal.msgSuccess("修改成功")
        open.value = false
        getList()
      })
    }
  })
}

/** 删除按钮操作 */
function handleDelete(row) {
  const questionIds = row.questionId || ids.value
  proxy.$modal.confirm('是否确认删除错题编号为"' + questionIds + '"的数据项？').then(function() {
    return delQuestion(questionIds)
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
.wb-label {
  color: var(--el-text-color-secondary);
  font-size: 12px;
  margin-bottom: 6px;
}
.wb-image-title {
  color: var(--el-text-color-secondary);
  font-size: 12px;
  margin-bottom: 6px;
}
.wb-image {
  width: 100%;
  height: 280px;
  border: 1px solid var(--el-border-color);
  border-radius: 4px;
  background-color: var(--el-fill-color-lighter);
}
.wb-image-empty {
  height: 280px;
  border: 1px dashed var(--el-border-color);
  border-radius: 4px;
  color: var(--el-text-color-placeholder);
  display: flex;
  align-items: center;
  justify-content: center;
}
.wb-section {
  margin-top: 18px;
}
.wb-text {
  white-space: pre-wrap;
  line-height: 1.7;
  padding: 12px;
  border-radius: 4px;
  background-color: var(--el-fill-color-lighter);
  min-height: 44px;
}
</style>
