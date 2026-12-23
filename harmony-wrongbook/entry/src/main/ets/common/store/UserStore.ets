import { preferences } from '@kit.ArkData';
import { common } from '@kit.AbilityKit';
import { AppConfig } from '../constants/AppConfig';

/**
 * 登录态存储：token 落盘到首选项，内存里保留一份供请求头使用。
 * 所有方法都是静态方法，页面里直接 UserStore.xxx 调用。
 */
export class UserStore {
  private static token: string = '';
  private static prefs: preferences.Preferences | null = null;
  private static initPromise: Promise<void> | null = null;

  /** 幂等初始化，多个页面重复调用只会真正执行一次 */
  static init(context: common.Context): Promise<void> {
    if (UserStore.initPromise === null) {
      UserStore.initPromise = UserStore.doInit(context);
    }
    return UserStore.initPromise;
  }

  private static async doInit(context: common.Context): Promise<void> {
    const prefs = await preferences.getPreferences(context, AppConfig.PREF_NAME);
    const value = await prefs.get(AppConfig.KEY_TOKEN, '');
    UserStore.prefs = prefs;
    UserStore.token = value as string;
  }

  static getToken(): string {
    return UserStore.token;
  }

  static hasToken(): boolean {
    return UserStore.token.length > 0;
  }

  /** 登录成功后调用，先写内存再落盘 */
  static async saveToken(token: string): Promise<void> {
    UserStore.token = token;
    const prefs = UserStore.prefs;
    if (prefs !== null) {
      await prefs.put(AppConfig.KEY_TOKEN, token);
      await prefs.flush();
    }
  }

  /** 退出登录或 token 失效时调用 */
  static async clearToken(): Promise<void> {
    UserStore.token = '';
    const prefs = UserStore.prefs;
    if (prefs !== null) {
      await prefs.delete(AppConfig.KEY_TOKEN);
      await prefs.flush();
    }
  }
}
