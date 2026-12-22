import request from '@/utils/request'

// 查询固定资产图片列表
export function listAssetImage(assetId) {
  return request({
    url: '/fixmanage/asset/image/list/' + assetId,
    method: 'get'
  })
}

// 新增固定资产图片（单张也按数组传递，序号自动追加到末尾）
export function addAssetImage(assetId, data) {
  return request({
    url: '/fixmanage/asset/image/' + assetId,
    method: 'post',
    data: data
  })
}

// 固定资产图片排序（imageId 必须属于该 assetId，sortNo 缺省时按数组顺序从 1 开始）
export function sortAssetImage(assetId, data) {
  return request({
    url: '/fixmanage/asset/image/sort/' + assetId,
    method: 'put',
    data: data
  })
}

// 删除固定资产图片（imageIds 为逗号分隔的多个图片ID）
export function delAssetImage(imageIds) {
  return request({
    url: '/fixmanage/asset/image/' + imageIds,
    method: 'delete'
  })
}
