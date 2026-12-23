import { AppConfig } from '../constants/AppConfig';

/** 地址处理：把后端返回的相对路径拼成可直接加载的完整地址 */
export class UrlUtil {
  /**
   * 图片地址拼接规则：后端基址 + /profile + 相对路径
   * - 已是 http/https 开头的地址原样返回
   * - /profile/xxx.jpg 直接拼基址
   * - wrongbook/xxx.jpg 自动补 /profile 前缀
   */
  static toImageUrl(path: string): string {
    if (path.length === 0) {
      return '';
    }
    if (path.indexOf('http://') === 0 || path.indexOf('https://') === 0) {
      return path;
    }
    let relative: string = path;
    if (!relative.startsWith('/')) {
      relative = '/' + relative;
    }
    if (relative !== '/profile' && !relative.startsWith('/profile/')) {
      relative = '/profile' + relative;
    }
    return AppConfig.BASE_URL + relative;
  }
}
