import { router } from '@kit.ArkUI';
import { common } from '@kit.AbilityKit';
import { AppConfig } from '../common/constants/AppConfig';
import { Theme } from '../common/constants/Theme';
import { Api } from '../common/net/Api';
import { UserStore } from '../common/store/UserStore';
import { Toast } from '../common/utils/Toast';

@Entry
@Component
struct LoginPage {
  @State username: string = '';
  @State password: string = '';
  @State loading: boolean = false;

  aboutToAppear(): void {
    this.checkLocalToken();
  }

  /** 本地已有 token 时直接进入首页 */
  private async checkLocalToken(): Promise<void> {
    try {
      await UserStore.init(getContext(this) as common.UIAbilityContext);
    } catch (err) {
      Toast.show('本地缓存初始化失败，可重新登录后重试');
      return;
    }
    if (UserStore.hasToken()) {
      router.replaceUrl({ url: 'pages/Home' });
    }
  }

  private async doLogin(): Promise<void> {
    const username: string = this.username.trim();
    const password: string = this.password;
    if (username.length === 0) {
      Toast.show('请输入账号');
      return;
    }
    if (password.length === 0) {
      Toast.show('请输入密码');
      return;
    }

    this.loading = true;
    try {
      const token: string = await Api.login(username, password);
      await UserStore.saveToken(token);
      Toast.show('登录成功');
      router.replaceUrl({ url: 'pages/Home' });
    } catch (err) {
      const error = err as Error;
      Toast.show(error.message.length > 0 ? error.message : '登录失败');
    } finally {
      this.loading = false;
    }
  }

  build() {
    Column() {
      Column({ space: 10 }) {
        Image($r('app.media.startIcon'))
          .width(72)
          .height(72)
          .borderRadius(20)
        Text('错题管理')
          .fontSize(26)
          .fontWeight(FontWeight.Bold)
          .fontColor(Theme.TEXT)
          .margin({ top: 6 })
        Text('拍一张，错题自动切块整理')
          .fontSize(13)
          .fontColor(Theme.TEXT_SUB)
      }
      .margin({ top: 92, bottom: 32 })

      Column({ space: 14 }) {
        TextInput({ placeholder: '请输入账号' })
          .height(46)
          .fontSize(15)
          .maxLength(50)
          .fontColor(Theme.TEXT)
          .placeholderColor(Theme.TEXT_WEAK)
          .backgroundColor(Theme.BG)
          .borderRadius(12)
          .padding({ left: 14, right: 14 })
          .onChange((value: string) => {
            this.username = value;
          })

        TextInput({ placeholder: '请输入密码' })
          .type(InputType.Password)
          .height(46)
          .fontSize(15)
          .maxLength(50)
          .fontColor(Theme.TEXT)
          .placeholderColor(Theme.TEXT_WEAK)
          .backgroundColor(Theme.BG)
          .borderRadius(12)
          .padding({ left: 14, right: 14 })
          .onChange((value: string) => {
            this.password = value;
          })

        Button() {
          Row({ space: 8 }) {
            if (this.loading) {
              LoadingProgress()
                .width(18)
                .height(18)
                .color(Color.White)
            }
            Text(this.loading ? '登录中…' : '登 录')
              .fontSize(16)
              .fontWeight(FontWeight.Medium)
              .fontColor(Color.White)
          }
          .justifyContent(FlexAlign.Center)
        }
        .width('100%')
        .height(46)
        .margin({ top: 4 })
        .backgroundColor(Theme.PRIMARY)
        .borderRadius(23)
        .enabled(!this.loading)
        .onClick(() => {
          this.doLogin();
        })
      }
      .width('100%')
      .padding(20)
      .backgroundColor(Theme.CARD)
      .borderRadius(Theme.RADIUS)

      Blank()

      Column({ space: 4 }) {
        Text('使用与管理系统一致的账号登录')
          .fontSize(12)
          .fontColor(Theme.TEXT_WEAK)
        Text('服务地址：' + AppConfig.BASE_URL)
          .fontSize(11)
          .fontColor(Theme.TEXT_WEAK)
      }
      .margin({ bottom: 26 })
    }
    .width('100%')
    .height('100%')
    .padding({ left: 24, right: 24 })
    .backgroundColor(Theme.BG)
  }
}
