import { BlockItem } from '../model/Types';

/**
 * 一次「拍照 -> 切题 -> 结果页」流程内的会话数据。
 * 只放在内存里，进程被杀后自然失效；跨页跳转时用它代替 url 参数传大对象。
 */
export class SessionStore {
  /** 本次照片 id，保存错题时回传后端 */
  static photoId: number = 0;
  /** 年级 */
  static grade: string = '';
  /** 科目 */
  static subject: string = '';
  /** 题块列表 */
  static blocks: BlockItem[] = [];
  /** 结果页保存完成后置 true，首页 onPageShow 时据此清空上一张照片 */
  static finished: boolean = false;

  static reset(): void {
    SessionStore.photoId = 0;
    SessionStore.blocks = [];
  }
}
