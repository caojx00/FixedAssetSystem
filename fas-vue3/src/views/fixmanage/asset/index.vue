<template>
   <div class="app-container">
      <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch">
         <el-form-item label="资产名称" prop="assetName">
            <el-input
               v-model="queryParams.assetName"
               placeholder="请输入资产名称"
               clearable
               style="width: 200px"
               @keyup.enter="handleQuery"
            />
         </el-form-item>
         <el-form-item label="资产编号" prop="assetCode">
            <el-input
               v-model="queryParams.assetCode"
               placeholder="请输入资产编号"
               clearable
               style="width: 200px"
               @keyup.enter="handleQuery"
            />
         </el-form-item>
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
         <el-form-item label="资产类别" prop="assetCategory">
            <el-select
               v-model="queryParams.assetCategory"
               placeholder="请选择资产类别"
               clearable
               style="width: 200px"
               @change="handleQueryCategoryChange"
            >
               <el-option
                  v-for="dict in fas_asset_category"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
               />
            </el-select>
         </el-form-item>
         <el-form-item label="资产类型" prop="assetType">
            <el-select v-model="queryParams.assetType" placeholder="请选择资产类型" clearable style="width: 200px">
               <el-option
                  v-for="dict in queryAssetTypeOptions"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
               />
            </el-select>
         </el-form-item>
         <el-form-item label="资产状态" prop="assetStatus">
            <el-select v-model="queryParams.assetStatus" placeholder="请选择资产状态" clearable style="width: 200px">
               <el-option
                  v-for="dict in fas_asset_status"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
               />
            </el-select>
         </el-form-item>
         <el-form-item>
            <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
            <el-button icon="Refresh" @click="resetQuery">重置</el-button>
         </el-form-item>
      </el-form>

      <el-row :gutter="10" class="mb8">
         <el-col :span="1.5">
            <el-button
               type="primary"
               plain
               icon="Plus"
               @click="handleAdd"
               v-hasPermi="['fixmanage:asset:add']"
            >新增</el-button>
         </el-col>
         <el-col :span="1.5">
            <el-button
               type="success"
               plain
               icon="Edit"
               :disabled="single"
               @click="handleUpdate"
               v-hasPermi="['fixmanage:asset:edit']"
            >修改</el-button>
         </el-col>
         <el-col :span="1.5">
            <el-button
               type="danger"
               plain
               icon="Delete"
               :disabled="multiple"
               @click="handleDelete"
               v-hasPermi="['fixmanage:asset:remove']"
            >删除</el-button>
         </el-col>
         <el-col :span="1.5">
            <el-button
               type="info"
               plain
               icon="Upload"
               @click="handleImport"
               v-hasPermi="['fixmanage:asset:import']"
            >导入</el-button>
         </el-col>
         <el-col :span="1.5">
            <el-button
               type="warning"
               plain
               icon="Download"
               @click="handleExport"
               v-hasPermi="['fixmanage:asset:export']"
            >导出</el-button>
         </el-col>
         <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
      </el-row>

      <el-table v-loading="loading" :data="assetList" @selection-change="handleSelectionChange">
         <el-table-column type="selection" width="55" align="center" />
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
         <el-table-column label="操作" width="220" align="center" fixed="right" class-name="small-padding fixed-width">
            <template #default="scope">
               <el-button link type="primary" icon="View" @click="handleViewData(scope.row)">详情</el-button>
               <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['fixmanage:asset:edit']">修改</el-button>
               <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['fixmanage:asset:remove']">删除</el-button>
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

      <!-- 添加或修改固定资产对话框 -->
      <el-dialog :title="title" v-model="open" width="600px" append-to-body class="scrollbar">
         <el-form ref="assetRef" :model="form" :rules="rules" label-width="90px">
            <el-form-item label="所属机构" prop="orgName">
               <el-select v-model="form.orgName" placeholder="请选择所属机构" style="width: 100%">
                  <el-option
                     v-for="dict in fas_asset_org"
                     :key="dict.value"
                     :label="dict.label"
                     :value="dict.value"
                  />
               </el-select>
            </el-form-item>
            <el-form-item label="位置" prop="location">
               <el-select v-model="form.location" placeholder="请选择位置" style="width: 100%">
                  <el-option
                     v-for="dict in fas_asset_location"
                     :key="dict.value"
                     :label="dict.label"
                     :value="dict.value"
                  />
               </el-select>
            </el-form-item>
            <el-form-item label="资产类别" prop="assetCategory">
               <el-select
                  v-model="form.assetCategory"
                  placeholder="请选择资产类别"
                  style="width: 100%"
                  @change="handleCategoryChange"
               >
                  <el-option
                     v-for="dict in fas_asset_category"
                     :key="dict.value"
                     :label="dict.label"
                     :value="dict.value"
                  />
               </el-select>
            </el-form-item>
            <el-form-item label="资产类型" prop="assetType">
               <el-select
                  v-model="form.assetType"
                  :placeholder="form.assetCategory ? '请选择资产类型' : '请先选择资产类别'"
                  :disabled="!form.assetCategory"
                  clearable
                  style="width: 100%"
               >
                  <el-option
                     v-for="dict in assetTypeOptions"
                     :key="dict.value"
                     :label="dict.label"
                     :value="dict.value"
                  />
               </el-select>
            </el-form-item>
            <el-form-item label="资产名称" prop="assetName">
               <el-input v-model="form.assetName" placeholder="请输入资产名称" />
            </el-form-item>
            <el-form-item label="资产编号" prop="assetCode">
               <el-input v-model="form.assetCode" placeholder="请输入资产编号" />
            </el-form-item>
            <el-form-item label="厂牌型号" prop="brandModel">
               <el-input v-model="form.brandModel" placeholder="请输入厂牌型号" />
            </el-form-item>
            <el-form-item label="采购日期" prop="purchaseDate">
               <el-date-picker
                  v-model="form.purchaseDate"
                  type="date"
                  value-format="YYYY-MM-DD"
                  placeholder="请选择采购日期"
                  style="width: 100%"
               />
            </el-form-item>
            <el-form-item label="采购价格" prop="purchasePrice">
               <el-input-number
                  v-model="form.purchasePrice"
                  :min="0"
                  :precision="2"
                  controls-position="right"
                  placeholder="请输入采购价格"
                  style="width: 100%"
               />
            </el-form-item>
            <el-form-item label="资产原值" prop="originalValue">
               <el-input-number
                  v-model="form.originalValue"
                  :min="0"
                  :precision="2"
                  controls-position="right"
                  placeholder="请输入资产原值"
                  style="width: 100%"
               />
            </el-form-item>
            <el-form-item label="资产状态" prop="assetStatus">
               <el-select v-model="form.assetStatus" placeholder="请选择资产状态" style="width: 100%">
                  <el-option
                     v-for="dict in fas_asset_status"
                     :key="dict.value"
                     :label="dict.label"
                     :value="dict.value"
                  />
               </el-select>
            </el-form-item>
            <el-form-item label="资产图片" prop="images">
               <image-upload v-model="imageUrls" :limit="9" :file-size="10" />
            </el-form-item>
            <el-form-item label="备注" prop="remark">
               <el-input v-model="form.remark" type="textarea" placeholder="请输入内容" />
            </el-form-item>
         </el-form>
         <template #footer>
            <div class="dialog-footer">
               <el-button type="primary" @click="submitForm">确 定</el-button>
               <el-button @click="cancel">取 消</el-button>
            </div>
         </template>
      </el-dialog>

      <!-- 资产详情抽屉 -->
      <asset-view-drawer ref="assetViewRef" />

      <excel-import-dialog
         ref="importAssetRef"
         title="资产导入"
         action="/fixmanage/asset/importData"
         template-action="/fixmanage/asset/importTemplate"
         template-file-name="asset_template"
         :show-update-support="false"
         @success="getList"
      />
   </div>
</template>

<script setup name="Asset">
import { listAsset, addAsset, delAsset, getAsset, updateAsset } from "@/api/fixmanage/asset"
import ExcelImportDialog from "@/components/ExcelImportDialog"
import AssetViewDrawer from "./view"

const { proxy } = getCurrentInstance()
const { fas_asset_org, fas_asset_location, fas_asset_category, fas_asset_type, fas_asset_status } = useDict(
  "fas_asset_org",
  "fas_asset_location",
  "fas_asset_category",
  "fas_asset_type",
  "fas_asset_status"
)

const assetList = ref([])
const open = ref(false)
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const total = ref(0)
const title = ref("")
// 图片组件绑定的相对路径串（逗号分隔，顺序即显示顺序）
const imageUrls = ref("")
// 打开编辑时图片的相对路径串，用于判断图片是否变更
const originalImageUrls = ref("")
// 图片原有信息（按 imageUrl 索引），保存时用于保留图片名称与备注
const imageMetaMap = ref({})
const baseUrl = import.meta.env.VITE_APP_BASE_API

const data = reactive({
  form: {},
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    assetName: undefined,
    assetCode: undefined,
    orgName: undefined,
    location: undefined,
    assetCategory: undefined,
    assetType: undefined,
    assetStatus: undefined
  },
  rules: {
    orgName: [{ required: true, message: "所属机构不能为空", trigger: "change" }],
    location: [{ required: true, message: "位置不能为空", trigger: "change" }],
    assetCategory: [{ required: true, message: "资产类别不能为空", trigger: "change" }],
    assetName: [{ required: true, message: "资产名称不能为空", trigger: "blur" }],
    assetCode: [{ required: true, message: "资产编号不能为空", trigger: "blur" }],
    assetStatus: [{ required: true, message: "资产状态不能为空", trigger: "change" }]
  }
})

const { queryParams, form, rules } = toRefs(data)

const IT_TYPE_VALUES = ["办公设备类", "服务器类", "基础设施类"]
const NON_IT_TYPE_VALUES = ["办公家具", "运输设备", "文体宣传"]

/** 资产类型仅展示当前资产类别下的选项 */
function filterAssetTypes(category) {
  if (category === "IT类") {
    return fas_asset_type.value.filter(item => IT_TYPE_VALUES.includes(item.value))
  }
  if (category === "非IT类") {
    return fas_asset_type.value.filter(item => NON_IT_TYPE_VALUES.includes(item.value))
  }
  return []
}

const assetTypeOptions = computed(() => filterAssetTypes(form.value.assetCategory))
const queryAssetTypeOptions = computed(() =>
  queryParams.value.assetCategory ? filterAssetTypes(queryParams.value.assetCategory) : fas_asset_type.value
)

/** 查询固定资产列表 */
function getList() {
  loading.value = true
  listAsset(queryParams.value).then(response => {
    assetList.value = response.rows
    total.value = response.total
    loading.value = false
  })
}

/** 取消按钮 */
function cancel() {
  open.value = false
  reset()
}

/** 表单重置 */
function reset() {
  form.value = {
    assetId: undefined,
    orgName: undefined,
    location: undefined,
    assetCategory: undefined,
    assetType: undefined,
    assetName: undefined,
    assetCode: undefined,
    brandModel: undefined,
    purchaseDate: undefined,
    purchasePrice: undefined,
    originalValue: undefined,
    assetStatus: undefined,
    remark: undefined
  }
  imageUrls.value = ""
  originalImageUrls.value = ""
  imageMetaMap.value = {}
  proxy.resetForm("assetRef")
}

/** 资产类别变更，清空已选资产类型（不同类别可选值不同） */
function handleCategoryChange() {
  form.value.assetType = undefined
}

/** 查询条件资产类别变更，清空已选资产类型 */
function handleQueryCategoryChange() {
  queryParams.value.assetType = undefined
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
  ids.value = selection.map(item => item.assetId)
  single.value = selection.length != 1
  multiple.value = !selection.length
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  open.value = true
  title.value = "添加固定资产"
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  const assetId = row.assetId || ids.value
  getAsset(assetId).then(response => {
    form.value = response.data
    initImages(response.data.images)
    open.value = true
    title.value = "修改固定资产"
  })
}

/** 详情按钮操作 */
function handleViewData(row) {
  proxy.$refs["assetViewRef"].open(row.assetId)
}

/** 去掉访问前缀，只保留图片相对路径 */
function toRelativeImageUrl(url) {
  if (!url) {
    return ""
  }
  return url.indexOf(baseUrl) === 0 ? url.substring(baseUrl.length) : url
}

/** 编辑时回填图片，顺序与后端返回的 sortNo 保持一致 */
function initImages(images) {
  const list = images || []
  const meta = {}
  list.forEach(item => {
    meta[item.imageUrl] = { imageName: item.imageName, remark: item.remark }
  })
  imageMetaMap.value = meta
  imageUrls.value = list.map(item => item.imageUrl).join(",")
  originalImageUrls.value = imageUrls.value
}

/** 组装提交用的图片数组，数组顺序即显示顺序 */
function buildImages() {
  return imageUrls.value.split(",").filter(url => url).map(url => {
    const imageUrl = toRelativeImageUrl(url)
    const meta = imageMetaMap.value[imageUrl] || {}
    return {
      imageUrl: imageUrl,
      imageName: meta.imageName || imageUrl.substring(imageUrl.lastIndexOf("/") + 1),
      remark: meta.remark
    }
  })
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["assetRef"].validate(valid => {
    if (valid) {
      const data = { ...form.value }
      // 图片未变化时不传 images（不改动图片）；有变化时传数组，空数组表示清空
      if (data.assetId == undefined || imageUrls.value !== originalImageUrls.value) {
        data.images = buildImages()
      } else {
        delete data.images
      }
      if (data.assetId != undefined) {
        updateAsset(data).then(() => {
          proxy.$modal.msgSuccess("修改成功")
          open.value = false
          getList()
        })
      } else {
        addAsset(data).then(() => {
          proxy.$modal.msgSuccess("新增成功")
          open.value = false
          getList()
        })
      }
    }
  })
}

/** 删除按钮操作 */
function handleDelete(row) {
  const assetIds = row.assetId || ids.value
  proxy.$modal.confirm('是否确认删除资产编号为"' + (row.assetCode || assetIds) + '"的数据项？').then(function() {
    return delAsset(assetIds)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {})
}

/** 导入按钮操作 */
function handleImport() {
  proxy.$refs["importAssetRef"].open()
}

/** 导出按钮操作（导出当前查询条件下的全部数据） */
function handleExport() {
  proxy.download("fixmanage/asset/export", {
    ...queryParams.value
  }, `asset_${new Date().getTime()}.xlsx`)
}

getList()
</script>
