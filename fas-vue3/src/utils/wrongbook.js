import { computed } from 'vue'
import { ElMessage } from 'element-plus'
import { saveAs } from 'file-saver'
import { blobValidate } from '@/utils/ruoyi'
import errorCode from '@/utils/errorCode'
import { useDict } from '@/utils/dict'
import { downloadPaper } from '@/api/wrongbook/paper'

/**
 * 按年级前缀判断学段
 *
 * @param {String} grade 年级，如 小学一年级、初中二年级、高中三年级
 * @returns {String} primary、junior、senior，无年级时返回空串
 */
export function gradeStage(grade) {
  if (!grade) {
    return ''
  }
  if (grade.indexOf('小学') === 0) {
    return 'primary'
  }
  if (grade.indexOf('初中') === 0) {
    return 'junior'
  }
  if (grade.indexOf('高中') === 0) {
    return 'senior'
  }
  return ''
}

/**
 * 合并多组字典选项并按 value 去重
 *
 * @param  {...Array} groups 字典选项数组
 * @returns {Array} 合并后的字典选项
 */
export function mergeDictOptions(...groups) {
  const options = []
  const seen = new Set()
  groups.forEach(group => {
    (group || []).forEach(item => {
      if (!seen.has(item.value)) {
        seen.add(item.value)
        options.push(item)
      }
    })
  })
  return options
}

/**
 * 错题科目字典：按学段取对应字典，年级为空时合并三个学段（全部九科）
 *
 * @returns {Object} allSubjects 全部科目选项；subjectOptions 按年级取科目选项
 */
export function useWbSubjects() {
  const { wb_subject_primary, wb_subject_junior, wb_subject_senior } = useDict(
    'wb_subject_primary',
    'wb_subject_junior',
    'wb_subject_senior'
  )
  const allSubjects = computed(() =>
    mergeDictOptions(wb_subject_primary.value, wb_subject_junior.value, wb_subject_senior.value)
  )
  /**
   * 取指定年级可选科目
   *
   * @param {String} grade 年级
   * @returns {Array} 科目字典选项
   */
  function subjectOptions(grade) {
    const stage = gradeStage(grade)
    if (stage === 'primary') {
      return wb_subject_primary.value
    }
    if (stage === 'junior') {
      return wb_subject_junior.value
    }
    if (stage === 'senior') {
      return wb_subject_senior.value
    }
    return allSubjects.value
  }
  return { allSubjects, subjectOptions }
}

/**
 * 拼接 /profile 资源访问地址（开发环境经 /dev-api 代理到后端）
 *
 * @param {String} path 访问路径，如 /profile/wrongbook/split/xxx.png
 * @returns {String} 可直接用于 img 的地址
 */
export function profileUrl(path) {
  if (!path) {
    return ''
  }
  return path.indexOf('http') === 0 ? path : import.meta.env.VITE_APP_BASE_API + path
}

/**
 * 下载试卷文件
 *
 * @param {Number} paperId 试卷ID
 * @param {String} format 文件格式：pdf、word
 */
export function downloadPaperFile(paperId, format) {
  return downloadPaper(paperId, format).then(async (data) => {
    if (!blobValidate(data)) {
      let message = '下载试卷文件失败'
      try {
        const rspObj = JSON.parse(await data.text())
        message = errorCode[rspObj.code] || rspObj.msg || message
      } catch (e) {
        // 返回内容不是标准JSON时保留默认提示
      }
      ElMessage.error(message)
      return false
    }
    const isPdf = format === 'pdf'
    const contentType = isPdf
      ? 'application/pdf'
      : 'application/vnd.openxmlformats-officedocument.wordprocessingml.document'
    saveAs(new Blob([data], { type: contentType }), '试卷_' + paperId + (isPdf ? '.pdf' : '.docx'))
    return true
  }).catch(() => false)
}
