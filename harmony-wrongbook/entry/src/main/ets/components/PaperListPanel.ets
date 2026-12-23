import { router } from '@kit.ArkUI';
import { AppConfig } from '../common/constants/AppConfig';
import { Theme } from '../common/constants/Theme';
import { PaperInfo, PaperListResponse } from '../common/model/Types';
import { Api } from '../common/net/Api';
import { Toast } from '../common/utils/Toast';

/** 首页「试卷」面板：试卷分页列表 + 进入详情 + 删除 */
@Component
export struct PaperListPanel {
  @State list: PaperInfo[] = [];
  @State pageNum: number = 0;
  @State total: number = 0;
  @State hasMore: boolean = true;
  @State loading: boolean = false;
  @State title: string = '';
  @Prop @Watch('onTick') tick: number = 0;

  aboutToAppear(): void {
    this.reload();
  }

  private onTick(): void {
    this.reload();
  }

  private reload(): void {
    this.load(true);
  }

  private async load(reset: boolean): Promise<void> {
    if (this.loading) {
      return;
    }
    if (!reset && !this.hasMore) {
      return;
    }
    this.loading = true;
    const targetPage: number = reset ? 1 : this.pageNum + 1;
    try {
      const res: PaperListResponse = await Api.listPapers(targetPage, AppConfig.PAGE_SIZE, this.title.trim());
      const rows: PaperInfo[] = res.rows === undefined ? [] : res.rows;
      const total: number = res.total === undefined ? 0 : res.total;
      if (reset) {
        this.list = rows;
      } else {
        this.list = this.list.concat(rows);
      }
      this.pageNum = targetPage;
      this.total = total;
      this.hasMore = rows.length > 0 && this.list.length < total;
    } catch (err) {
      const error = err as Error;
      Toast.show(error.message.length > 0 ? error.message : '加载试卷失败');
      if (reset) {
        this.list = [];
        this.total = 0;
        this.hasMore = false;
      }
    } finally {
      this.loading = false;
    }
  }

  private openDetail(paper: PaperInfo): void {
    const params: Record<string, number> = { 'id': paper.paperId };
    router.pushUrl({ url: 'pages/PaperDetail', params: params });
  }

  private confirmDelete(paper: PaperInfo): void {
    AlertDialog.show({
      title: '删除试卷',
      message: '确定删除「' + paper.title + '」吗？删除后不可恢复。',
      autoCancel: true,
      primaryButton: {
        value: '取消',
        action: () => {
        }
      },
      secondaryButton: {
        value: '删除',
        fontColor: Theme.DANGER,
        action: () => {
          this.doDelete(paper.paperId);
        }
      }
    });
  }

  private async doDelete(id: number): Promise<void> {
    try {
      await Api.deletePapers(String(id));
      Toast.show('已删除');
      this.reload();
    } catch (err) {
      const error = err as Error;
      Toast.show(error.message.length > 0 ? error.message : '删除失败');
    }
  }

  @Builder
  searchArea() {
    Row({ space: 8 }) {
      TextInput({ placeholder: '搜索试卷标题' })
        .layoutWeight(1)
        .height(38)
        .fontSize(13)
        .backgroundColor(Theme.BG)
        .borderRadius(19)
        .padding({ left: 14, right: 14 })
        .onChange((value: string) => {
          this.title = value;
        })
        .onSubmit(() => {
          this.reload();
        })

      Button('搜索')
        .height(38)
        .fontSize(13)
        .fontColor(Color.White)
        .backgroundColor(Theme.PRIMARY)
        .borderRadius(19)
        .padding({ left: 16, right: 16 })
        .onClick(() => {
          this.reload();
        })
    }
    .width('100%')
    .padding({ left: 16, right: 16, top: 10, bottom: 6 })
  }

  @Builder
  emptyView() {
    Column({ space: 8 }) {
      Text('还没有生成过试卷')
        .fontSize(14)
        .fontColor(Theme.TEXT_SUB)
      Text('去「错题本」勾选题目后可以生成试卷')
        .fontSize(12)
        .fontColor(Theme.TEXT_WEAK)
    }
    .width('100%')
    .layoutWeight(1)
    .justifyContent(FlexAlign.Center)
  }

  @Builder
  paperItem(paper: PaperInfo) {
    Column({ space: 8 }) {
      Row({ space: 8 }) {
        Text(paper.title)
          .fontSize(15)
          .fontWeight(FontWeight.Medium)
          .fontColor(Theme.TEXT)
          .layoutWeight(1)
          .maxLines(1)
          .textOverflow({ overflow: TextOverflow.Ellipsis })

        Text('删除')
          .fontSize(12)
          .fontColor(Theme.DANGER)
          .padding(6)
          .onClick(() => {
            this.confirmDelete(paper);
          })
      }
      .width('100%')
      .alignItems(VerticalAlign.Center)

      Row({ space: 10 }) {
        Text(paper.grade)
          .fontSize(10)
          .fontColor(Theme.PRIMARY)
          .backgroundColor(Theme.PRIMARY_LIGHT)
          .borderRadius(8)
          .padding({ left: 6, right: 6, top: 2, bottom: 2 })
        Text(paper.subject)
          .fontSize(10)
          .fontColor(Theme.TEXT_SUB)
        Text('共 ' + (paper.questionCount === undefined ? 0 : paper.questionCount) + ' 题')
          .fontSize(10)
          .fontColor(Theme.TEXT_SUB)
        Text('总分 ' + (paper.totalScore === undefined ? 0 : paper.totalScore))
          .fontSize(10)
          .fontColor(Theme.TEXT_SUB)
        Blank()
        Text(paper.createTime === undefined ? '' : paper.createTime)
          .fontSize(10)
          .fontColor(Theme.TEXT_WEAK)
      }
      .width('100%')
      .alignItems(VerticalAlign.Center)
    }
    .width('100%')
    .padding(14)
    .backgroundColor(Theme.CARD)
    .borderRadius(Theme.RADIUS)
    .onClick(() => {
      this.openDetail(paper);
    })
  }

  @Builder
  listFooter() {
    Row() {
      if (this.loading) {
        LoadingProgress()
          .width(20)
          .height(20)
          .color(Theme.PRIMARY)
      } else if (this.list.length > 0) {
        Text(this.hasMore ? '上拉加载更多' : '没有更多了')
          .fontSize(11)
          .fontColor(Theme.TEXT_WEAK)
      }
    }
    .width('100%')
    .height(40)
    .justifyContent(FlexAlign.Center)
  }

  build() {
    Column() {
      this.searchArea()

      if (this.list.length === 0 && !this.loading) {
        this.emptyView()
      } else {
        List({ space: 10 }) {
          ForEach(this.list, (paper: PaperInfo) => {
            ListItem() {
              this.paperItem(paper)
            }
          }, (paper: PaperInfo) => 'paper-' + paper.paperId)

          ListItem() {
            this.listFooter()
          }
        }
        .width('100%')
        .layoutWeight(1)
        .padding({ left: 16, right: 16 })
        .scrollBar(BarState.Off)
        .onReachEnd(() => {
          this.load(false);
        })
      }

      Row() {
        Text('共 ' + this.total + ' 份试卷')
          .fontSize(11)
          .fontColor(Theme.TEXT_WEAK)
      }
      .width('100%')
      .height(28)
      .justifyContent(FlexAlign.Center)
    }
    .width('100%')
    .height('100%')
    .backgroundColor(Theme.BG)
  }
}
