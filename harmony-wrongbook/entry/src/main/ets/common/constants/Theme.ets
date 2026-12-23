/** 页面统一的视觉规范，避免颜色散落在各个页面里 */
export class Theme {
  /** 主色 */
  static readonly PRIMARY: string = '#3B6EF6';
  /** 主色浅底 */
  static readonly PRIMARY_LIGHT: string = '#EAF0FF';
  /** 页面背景 */
  static readonly BG: string = '#F5F6FA';
  /** 卡片背景 */
  static readonly CARD: string = '#FFFFFF';
  /** 主要文字 */
  static readonly TEXT: string = '#1F2430';
  /** 次要文字 */
  static readonly TEXT_SUB: string = '#8A90A2';
  /** 更浅的说明文字 */
  static readonly TEXT_WEAK: string = '#B0B4C4';
  /** 分割线 */
  static readonly LINE: string = '#EDEFF5';
  /** 图片占位底色 */
  static readonly IMAGE_BG: string = '#F3F5FA';
  /** 危险操作 */
  static readonly DANGER: string = '#E5484D';
  /** 圆角 */
  static readonly RADIUS: number = 16;
}
