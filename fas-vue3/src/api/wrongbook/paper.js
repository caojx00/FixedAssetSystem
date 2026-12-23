import request from '@/utils/request'

// 查询试卷列表
export function listPaper(query) {
  return request({
    url: '/wrongbook/paper/list',
    method: 'get',
    params: query
  })
}

// 查询试卷详情（含题目、顺序、分值）
export function getPaper(paperId) {
  return request({
    url: '/wrongbook/paper/' + paperId,
    method: 'get'
  })
}

// 组卷生成试卷
export function generatePaper(data) {
  return request({
    url: '/wrongbook/paper/generate',
    method: 'post',
    data: data
  })
}

// 删除试卷
export function delPaper(paperId) {
  return request({
    url: '/wrongbook/paper/' + paperId,
    method: 'delete'
  })
}

// 下载试卷文件（format：pdf、word）
export function downloadPaper(paperId, format) {
  return request({
    url: '/wrongbook/paper/download/' + paperId,
    method: 'get',
    params: { format: format },
    responseType: 'blob'
  })
}
