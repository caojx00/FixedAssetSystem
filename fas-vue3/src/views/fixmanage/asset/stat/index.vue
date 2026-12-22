<template>
   <div class="app-container">
      <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch">
         <el-form-item label="所属机构" prop="orgName">
            <el-select v-model="queryParams.orgName" placeholder="请选择所属机构" clearable style="width: 200px">
               <el-option
                  v-for="dict in fas_asset_org"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
               />
            </el-select>
         </el-form-item>
         <el-form-item label="位置" prop="location">
            <el-select v-model="queryParams.location" placeholder="请选择位置" clearable style="width: 200px">
               <el-option
                  v-for="dict in fas_asset_location"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
               />
            </el-select>
         </el-form-item>
         <el-form-item label="资产状态" prop="assetStatusList">
            <el-select
               v-model="queryParams.assetStatusList"
               placeholder="请选择资产状态"
               multiple
               collapse-tags
               collapse-tags-tooltip
               clearable
               style="width: 260px"
            >
               <el-option
                  v-for="dict in fas_asset_status"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
               />
            </el-select>
         </el-form-item>
         <el-form-item>
            <el-button type="primary" icon="Search" @click="getList">搜索</el-button>
            <el-button icon="Refresh" @click="resetQuery">重置</el-button>
         </el-form-item>
      </el-form>

      <el-row :gutter="10" class="mb8">
         <el-col :span="1.5">
            <el-button
               type="warning"
               plain
               icon="Download"
               @click="handleExport"
               v-hasPermi="['fixmanage:assetStat:export']"
            >导出</el-button>
         </el-col>
         <el-col :span="1.5">
            <span class="drill-tip">提示：点击表格中的任意统计行，可查看该组合下的资产明细</span>
         </el-col>
         <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
      </el-row>

      <el-table
         v-loading="loading"
         :data="statList"
         show-summary
         :summary-method="getSummaries"
         :row-style="{ cursor: 'pointer' }"
         @row-click="handleRowClick"
         border
      >
         <el-table-column label="资产类别" prop="assetCategory" align="center" min-width="110" />
         <el-table-column label="资产类型" prop="assetType" align="center" min-width="110" />
         <el-table-column label="资产状态" prop="assetStatus" align="center" min-width="110" />
         <el-table-column label="资产数量" prop="assetCount" align="center" width="110" />
         <el-table-column label="采购价格合计" prop="purchasePriceTotal" align="center" width="180">
            <template #default="scope">{{ formatAmount(scope.row.purchasePriceTotal) }}</template>
         </el-table-column>
         <el-table-column label="资产原值合计" prop="originalValueTotal" align="center" width="180">
            <template #default="scope">{{ formatAmount(scope.row.originalValueTotal) }}</template>
         </el-table-column>
      </el-table>

      <!-- 统计组合下钻的资产明细 -->
      <el-dialog v-model="detailOpen" title="资产明细" width="1180px" append-to-body>
         <div class="detail-summary">
            资产类别：{{ detailQuery.assetCategory }}　资产类型：{{ detailQuery.assetType }}　资产状态：{{ detailQuery.assetStatus }}
            <span v-if="detailQuery.orgName">　所属机构：{{ detailQuery.orgName }}</span>
            <span v-if="detailQuery.location">　位置：{{ detailQuery.location }}</span>
         </div>
         <el-table v-loading="detailLoading" :data="detailList" border max-height="480">
            <el-table-column label="资产编号" align="center" prop="assetCode" width="140" />
            <el-table-column label="资产名称" align="center" prop="assetName" min-width="140" :show-overflow-tooltip="true" />
            <el-table-column label="所属机构" align="center" prop="orgName" width="100" />
            <el-table-column label="位置" align="center" prop="location" width="110" />
            <el-table-column label="资产类别" align="center" prop="assetCategory" width="100">
               <template #default="scope">
                  <dict-tag :options="fas_asset_category" :value="scope.row.assetCategory" />
               </template>
            </el-table-column>
            <el-table-column label="资产类型" align="center" prop="assetType" width="110" />
            <el-table-column label="厂牌型号" align="center" prop="brandModel" width="140" :show-overflow-tooltip="true" />
            <el-table-column label="采购日期" align="center" prop="purchaseDate" width="110" />
            <el-table-column label="采购价格" align="center" prop="purchasePrice" width="110" />
            <el-table-column label="资产原值" align="center" prop="originalValue" width="110" />
            <el-table-column label="资产状态" align="center" prop="assetStatus" width="100">
               <template #default="scope">
                  <dict-tag :options="fas_asset_status" :value="scope.row.assetStatus" />
               </template>
            </el-table-column>
         </el-table>
         <pagination
            v-show="detailTotal > 0"
            :total="detailTotal"
            v-model:page="detailQuery.pageNum"
            v-model:limit="detailQuery.pageSize"
            @pagination="getDetailList"
         />
      </el-dialog>
   </div>
</template>

<script setup name="AssetStat">
import { listAssetStat, getAssetStatDetail } from "@/api/fixmanage/assetStat"

const { proxy } = getCurrentInstance()
const { fas_asset_org, fas_asset_location, fas_asset_category, fas_asset_status } =
  useDict("fas_asset_org", "fas_asset_location", "fas_asset_category", "fas_asset_status")

const statList = ref([])
const loading = ref(false)
const showSearch = ref(true)

const detailOpen = ref(false)
const detailLoading = ref(false)
const detailList = ref([])
const detailTotal = ref(0)

const data = reactive({
  queryParams: {
    orgName: undefined,
    location: undefined,
    assetStatusList: []
  }
})

const { queryParams } = toRefs(data)

const detailQuery = reactive({
  pageNum: 1,
  pageSize: 10,
  assetCategory: undefined,
  assetType: undefined,
  assetStatus: undefined,
  orgName: undefined,
  location: undefined
})

/** 组装查询参数（资产状态多选转为逗号串，后端按列表接收） */
function buildQuery() {
  return {
    ...queryParams.value,
    assetStatusList: queryParams.value.assetStatusList.join(",")
  }
}

/** 查询统计报表数据 */
function getList() {
  loading.value = true
  listAssetStat(buildQuery()).then(response => {
    statList.value = response.data || []
  }).finally(() => {
    loading.value = false
  })
}

/** 重置按钮操作 */
function resetQuery() {
  proxy.resetForm("queryRef")
  getList()
}

/** 点击统计行，下钻查看该组合的资产明细 */
function handleRowClick(row) {
  detailQuery.pageNum = 1
  detailQuery.assetCategory = row.assetCategory
  detailQuery.assetType = row.assetType
  detailQuery.assetStatus = row.assetStatus
  detailQuery.orgName = queryParams.value.orgName
  detailQuery.location = queryParams.value.location
  detailOpen.value = true
  getDetailList()
}

/** 查询下钻明细数据 */
function getDetailList() {
  detailLoading.value = true
  getAssetStatDetail(detailQuery).then(response => {
    detailList.value = response.rows
    detailTotal.value = response.total
  }).finally(() => {
    detailLoading.value = false
  })
}

/** 金额格式化（保留两位小数，千分位分隔） */
function formatAmount(value) {
  if (value === null || value === undefined || value === "") {
    return "0.00"
  }
  return Number(value).toLocaleString("zh-CN", { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

/** 合计行 */
function getSummaries(param) {
  const { columns, data } = param
  const sums = []
  columns.forEach((column, index) => {
    if (index === 0) {
      sums[index] = "合计"
      return
    }
    const values = data.map(item => Number(item[column.property]))
    if (!values.every(value => isNaN(value))) {
      sums[index] = values.reduce((prev, curr) => {
        const value = Number(curr)
        if (!isNaN(value)) {
          return prev + value
        }
        return prev
      }, 0)
      if (column.property !== "assetCount") {
        sums[index] = formatAmount(sums[index])
      }
    } else {
      sums[index] = ""
    }
  })
  return sums
}

/** 导出按钮操作（导出当前查询条件下的全部统计数据） */
function handleExport() {
  proxy.download("fixmanage/assetStat/export", buildQuery(), `asset_stat_${new Date().getTime()}.xlsx`)
}

getList()
</script>

<style scoped>
.drill-tip {
  line-height: 32px;
  color: #909399;
  font-size: 13px;
}

.detail-summary {
  margin-bottom: 10px;
  color: #606266;
  font-size: 13px;
}
</style>
