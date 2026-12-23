import { router } from '@kit.ArkUI';
import { common } from '@kit.AbilityKit';
import { Theme } from '../common/constants/Theme';
import { SessionStore } from '../common/store/SessionStore';
import { UserStore } from '../common/store/UserStore';
import { Toast } from '../common/utils/Toast';
import { PaperListPanel } from '../components/PaperListPanel';
import { PhotoPanel } from '../components/PhotoPanel';
import { QuestionListPanel } from '../components/QuestionListPanel';

/**
 * 首页容器：底部导航串起「拍照 / 错题本 / 试卷」三个面板。
 * tick 在页面显示与切换 tab 时递增，面板通过 @Watch 刷新数据。
 */
@Entry
@Component
struct HomePage {
  @State currentTab: number = 0;
  @State tick: number = 0;

  aboutToAppear(): void {
    const context = getContext(this) as common.UIAbilityContext;
    UserStore.init(context).catch(() => {
      Toast.show('本地缓存初始化失败');
    });
  }

  onPageShow(): void {
    this.tick = this.tick + 1;
  }

  private confirmLogout(): void {
    AlertDialog.show({
      title: '退出登录',
      message: '退出后需要重新输入账号密码',
      autoCancel: true,
      primaryButton: {
        value: '取消',
        action: () => {
        }
      },
      secondaryButton: {
        value: '退出',
        fontColor: Theme.DANGER,
        action: () => {
          this.logout();
        }
      }
    });
  }

  private async logout(): Promise<void> {
    SessionStore.reset();
    SessionStore.finished = false;
    await UserStore.clearToken();
    router.replaceUrl({ url: 'pages/Login' });
  }

  @Builder
  tabItem(title: string, index: number) {
    Column({ space: 4 }) {
      Row()
        .width(22)
        .height(3)
        .borderRadius(2)
        .backgroundColor(this.currentTab === index ? Theme.PRIMARY : Color.Transparent)
      Text(title)
        .fontSize(12)
        .fontColor(this.currentTab === index ? Theme.PRIMARY : Theme.TEXT_SUB)
        .fontWeight(this.currentTab === index ? FontWeight.Medium : FontWeight.Normal)
    }
    .width('100%')
    .height('100%')
    .justifyContent(FlexAlign.Center)
  }

  build() {
    Column() {
      Row({ space: 8 }) {
        Text('错题整理')
          .fontSize(20)
          .fontWeight(FontWeight.Bold)
          .fontColor(Theme.TEXT)
          .layoutWeight(1)

        Text('退出')
          .fontSize(13)
          .fontColor(Theme.TEXT_SUB)
          .padding(8)
          .onClick(() => {
            this.confirmLogout();
          })
      }
      .width('100%')
      .padding({ left: 16, right: 12, top: 8, bottom: 2 })
      .alignItems(VerticalAlign.Center)

      Tabs({ barPosition: BarPosition.End }) {
        TabContent() {
          PhotoPanel({ tick: this.tick })
        }
        .tabBar(this.tabItem('拍照', 0))

        TabContent() {
          QuestionListPanel({ tick: this.tick })
        }
        .tabBar(this.tabItem('错题本', 1))

        TabContent() {
          PaperListPanel({ tick: this.tick })
        }
        .tabBar(this.tabItem('试卷', 2))
      }
      .width('100%')
      .layoutWeight(1)
      .barMode(BarMode.Fixed)
      .barHeight(56)
      .scrollable(false)
      .onChange((index: number) => {
        this.currentTab = index;
        this.tick = this.tick + 1;
      })
    }
    .width('100%')
    .height('100%')
    .backgroundColor(Theme.BG)
  }
}
