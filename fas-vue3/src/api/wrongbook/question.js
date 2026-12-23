import request from '@/utils/request'

// 查询错题列表
export function listQuestion(query) {
  return request({
    url: '/wrongbook/question/list',
    method: 'get',
    params: query
  })
}

// 查询错题详情
export function getQuestion(questionId) {
  return request({
    url: '/wrongbook/question/' + questionId,
    method: 'get'
  })
}

// 修改错题
export function updateQuestion(data) {
  return request({
    url: '/wrongbook/question',
    method: 'put',
    data: data
  })
}

// 删除错题
export function delQuestion(questionId) {
  return request({
    url: '/wrongbook/question/' + questionId,
    method: 'delete'
  })
}
