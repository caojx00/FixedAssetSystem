/**
 * 全局配置：后端地址等常量集中在此，业务代码里不要再出现 IP 或域名。
 *
 * 修改方法：只改 BASE_URL 一处即可。
 * - 真机调试：填写电脑在同一局域网内的 IP，例如 http://192.168.1.20:8080
 * - 模拟器调试：宿主机地址一般是 http://10.0.2.2:8080
 * 地址结尾不要带 "/"，接口路径内部已按 "/xxx" 拼接。
 */
export class AppConfig {
  /** 后端根地址（RuoYi 后端 fas-admin，默认端口 8080） */
  static readonly BASE_URL: string = 'http://192.168.1.100:8080';

  /** 建立连接超时（毫秒） */
  static readonly CONNECT_TIMEOUT: number = 15000;

  /** 普通接口读取超时（毫秒） */
  static readonly READ_TIMEOUT: number = 30000;

  /** 上传切题、去手写等耗时接口的读取超时（毫秒） */
  static readonly UPLOAD_TIMEOUT: number = 120000;

  /** 首选项数据库名称 */
  static readonly PREF_NAME: string = 'wrongbook_prefs';

  /** token 在首选项中的键名 */
  static readonly KEY_TOKEN: string = 'wb_token';

  /** 上传文件时使用的表单字段名，需与后端一致 */
  static readonly FIELD_FILE: string = 'file';

  /** 列表页每页条数 */
  static readonly PAGE_SIZE: number = 10;
}
