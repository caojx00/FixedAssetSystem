import request from '@/utils/request'

// 查询拍照切题记录列表
export function listPhoto(query) {
  return request({
    url: '/wrongbook/photo/list',
    method: 'get',
    params: query
  })
}

// 查询拍照切题记录详情（含OCR原始返回）
export function getPhoto(photoId) {
  return request({
    url: '/wrongbook/photo/' + photoId,
    method: 'get'
  })
}
