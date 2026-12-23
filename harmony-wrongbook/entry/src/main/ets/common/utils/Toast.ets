import { promptAction } from '@kit.ArkUI';

/** 轻提示封装，统一时长，避免各页面各写一套 */
export class Toast {
  static show(message: string): void {
    if (message.length === 0) {
      return;
    }
    try {
      promptAction.showToast({ message: message, duration: 2200 });
    } catch (err) {
      // 提示失败不影响主流程，直接忽略
    }
  }
}
