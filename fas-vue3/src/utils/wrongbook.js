import { ElMessage } from 'element-plus'
import { saveAs } from 'file-saver'
import { blobValidate } from '@/utils/ruoyi'
import errorCode from '@/utils/errorCode'
import { downloadPaper } from '@/api/wrongbook/paper'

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
