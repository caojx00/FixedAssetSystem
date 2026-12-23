import { systemShare } from '@kit.ShareKit';
import { uniformTypeDescriptor as utd } from '@kit.ArkData';
import { fileUri } from '@kit.CoreFileKit';
import { common } from '@kit.AbilityKit';

/**
 * 系统分享（Share Kit）。
 * 下载到应用缓存目录的文件，通过 fileUri 转成应用文件 uri 后交给系统分享面板，
 * 由系统完成对其他应用的临时读权限授权。
 */
export class ShareUtil {
  /**
   * 拉起系统分享面板
   * @param filePath 应用沙箱内的文件绝对路径
   * @param title 分享时展示的标题
   * @param isPdf true 按 PDF 类型分享，false 按 Word(docx) 类型分享
   */
  static async shareFile(context: common.UIAbilityContext, filePath: string,
    title: string, isPdf: boolean): Promise<void> {
    const data: systemShare.SharedData = new systemShare.SharedData({
      utd: isPdf ? utd.UniformDataType.PDF : utd.UniformDataType.WORDPROCESSINGML_DOCUMENT,
      uri: fileUri.getUriFromPath(filePath),
      title: title
    });
    const controller: systemShare.ShareController = new systemShare.ShareController(data);
    await controller.show(context, {
      previewMode: systemShare.SharePreviewMode.DETAIL,
      selectionMode: systemShare.SelectionMode.SINGLE
    });
  }
}
