import request from '@/utils/request'

// 查询固定资产统计报表
export function listAssetStat(query) {
  return request({
    url: '/fixmanage/assetStat/list',
    method: 'get',
    params: query
  })
}

// 查询统计组合下的资产明细列表
export function getAssetStatDetail(query) {
  return request({
    url: '/fixmanage/assetStat/detail',
    method: 'get',
    params: query
  })
}
