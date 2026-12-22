<template>
   <div class="app-container asset-stat-chart">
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
            <span class="drill-tip">提示：点击柱条可下钻查看该组合的资产明细</span>
         </el-col>
         <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
      </el-row>

      <el-card shadow="never" class="chart-card" v-loading="loading">
         <template #header>
            <div class="chart-header">
               <div class="chart-header-left">
                  <span class="chart-title">采购价格 / 资产原值统计</span>
                  <span class="chart-subtitle">按资产类别 + 资产类型 + 资产状态组合汇总</span>
               </div>
               <span class="chart-count">共 {{ statList.length }} 个组合</span>
            </div>
         </template>
         <div v-show="statList.length > 0" ref="chartRef" class="stat-chart" :style="{ height: chartHeight + 'px' }"></div>
         <el-empty v-show="statList.length === 0" description="暂无统计数据" />
      </el-card>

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

<script setup name="AssetStatChart">
import * as echarts from "echarts"
import { listAssetStat, getAssetStatDetail } from "@/api/fixmanage/assetStat"

const { proxy } = getCurrentInstance()
const { fas_asset_org, fas_asset_location, fas_asset_category, fas_asset_status } =
  useDict("fas_asset_org", "fas_asset_location", "fas_asset_category", "fas_asset_status")

const statList = ref([])
const loading = ref(false)
const showSearch = ref(true)
const chartRef = ref(null)

const detailOpen = ref(false)
const detailLoading = ref(false)
const detailList = ref([])
const detailTotal = ref(0)

let chartInstance = null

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

/** 图表高度随组合数量自适应 */
const chartHeight = computed(() => Math.max(360, statList.value.length * 52 + 100))

/** 组装查询参数（资产状态多选转为逗号串，后端按列表接收） */
function buildQuery() {
  return {
    ...queryParams.value,
    assetStatusList: queryParams.value.assetStatusList.join(",")
  }
}

/** 查询统计数据并渲染图表 */
function getList() {
  loading.value = true
  listAssetStat(buildQuery()).then(response => {
    statList.value = response.data || []
  }).finally(() => {
    loading.value = false
    nextTick(() => renderChart())
  })
}

/** 渲染图表 */
function renderChart() {
  if (!chartRef.value || statList.value.length === 0) {
    return
  }
  if (!chartInstance) {
    chartInstance = echarts.init(chartRef.value)
    chartInstance.on("click", params => {
      const row = statList.value[params.dataIndex]
      if (row) {
        handleRowClick(row)
      }
    })
  }
  const labels = statList.value.map(item => `${item.assetCategory} / ${item.assetType} / ${item.assetStatus}`)
  chartInstance.setOption({
    animationDuration: 700,
    animationEasing: "cubicOut",
    color: ["#409eff", "#67c23a"],
    tooltip: {
      trigger: "axis",
      axisPointer: { type: "shadow", shadowStyle: { color: "rgba(64, 158, 255, 0.06)" } },
      backgroundColor: "#ffffff",
      borderColor: "#e4e7ed",
      borderWidth: 1,
      padding: [10, 14],
      textStyle: { color: "#303133", fontSize: 13 },
      extraCssText: "box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08); border-radius: 6px;",
      formatter: params => {
        const row = statList.value[params[0].dataIndex] || {}
        const lines = [`<div style="margin-bottom:6px;font-weight:600;">${params[0].axisValue}</div>`]
        lines.push(`<div style="color:#909399;margin-bottom:6px;">资产数量：${row.assetCount || 0}</div>`)
        params.forEach(item => {
          lines.push(`<div style="margin:2px 0;">${item.marker}${item.seriesName}` +
            `<span style="float:right;margin-left:28px;font-weight:600;">${formatAmount(item.value)}</span></div>`)
        })
        return lines.join("")
      }
    },
    legend: {
      top: 0,
      right: 0,
      icon: "roundRect",
      itemWidth: 12,
      itemHeight: 8,
      itemGap: 20,
      textStyle: { color: "#606266", fontSize: 12 }
    },
    grid: { left: 10, right: 96, top: 44, bottom: 10, containLabel: true },
    xAxis: {
      type: "value",
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { color: "#909399", fontSize: 12, formatter: compactAmount },
      splitLine: { lineStyle: { color: "#ebeef5", type: "dashed" } }
    },
    yAxis: {
      type: "category",
      data: labels,
      inverse: true,
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { color: "#606266", fontSize: 12, width: 210, overflow: "truncate" }
    },
    series: [
      {
        name: "采购价格合计",
        type: "bar",
        barMaxWidth: 16,
        itemStyle: { color: "#409eff", borderRadius: [0, 4, 4, 0] },
        label: {
          show: true,
          position: "right",
          distance: 8,
          color: "#606266",
          fontSize: 12,
          formatter: params => compactAmount(params.value)
        },
        data: statList.value.map(item => Number(item.purchasePriceTotal))
      },
      {
        name: "资产原值合计",
        type: "bar",
        barMaxWidth: 16,
        itemStyle: { color: "#67c23a", borderRadius: [0, 4, 4, 0] },
        label: {
          show: true,
          position: "right",
          distance: 8,
          color: "#606266",
          fontSize: 12,
          formatter: params => compactAmount(params.value)
        },
        data: statList.value.map(item => Number(item.originalValueTotal))
      }
    ]
  }, true)
  chartInstance.resize()
}

/** 重置按钮操作 */
function resetQuery() {
  proxy.resetForm("queryRef")
  getList()
}

/** 点击柱条，下钻查看该组合的资产明细 */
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

/** 金额缩写（万 / 亿） */
function compactAmount(value) {
  const num = Number(value) || 0
  if (Math.abs(num) >= 100000000) {
    return trimZero(num / 100000000) + "亿"
  }
  if (Math.abs(num) >= 10000) {
    return trimZero(num / 10000) + "万"
  }
  return String(num)
}

function trimZero(value) {
  return Number(value.toFixed(1)).toString()
}

/** 导出按钮操作（导出当前查询条件下的统计数据） */
function handleExport() {
  proxy.download("fixmanage/assetStat/export", buildQuery(), `asset_stat_${new Date().getTime()}.xlsx`)
}

function handleResize() {
  if (chartInstance) {
    chartInstance.resize()
  }
}

onMounted(() => {
  window.addEventListener("resize", handleResize)
  getList()
})

onBeforeUnmount(() => {
  window.removeEventListener("resize", handleResize)
  if (chartInstance) {
    chartInstance.dispose()
    chartInstance = null
  }
})
</script>

<style scoped>
.drill-tip {
  line-height: 32px;
  color: #909399;
  font-size: 13px;
}

.chart-card {
  border-radius: 8px;
}

.chart-card :deep(.el-card__header) {
  padding: 14px 20px;
  border-bottom: 1px solid #f0f2f5;
}

.chart-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.chart-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.chart-subtitle {
  margin-left: 10px;
  font-size: 12px;
  color: #909399;
}

.chart-count {
  font-size: 12px;
  color: #909399;
}

.stat-chart {
  width: 100%;
}

.detail-summary {
  margin-bottom: 10px;
  color: #606266;
  font-size: 13px;
}
</style>
