import { router } from '@kit.ArkUI';
import { common } from '@kit.AbilityKit';
import { Theme } from '../common/constants/Theme';
import { IdParams, PaperInfo, PaperQuestionItem } from '../common/model/Types';
import { Api } from '../common/net/Api';
import { FileUtil } from '../common/utils/FileUtil';
import { ShareUtil } from '../common/utils/ShareUtil';
import { Toast } from '../common/utils/Toast';

/** 试卷详情：试卷信息 + 题目列表，支持下载 PDF/Word 并拉起系统分享、删除试卷 */
@Entry
@Component
struct PaperDetailPage {
  @State loading: boolean = true;
  @State downloading: boolean = false;
  @State title: string = '';
  @State grade: string = '';
  @State subject: string = '';
  @State includeAnswer: boolean = false;
  @State totalScore: number = 0;
  @State questionCount: number = 0;
  @State questions: PaperQuestionItem[] = [];
  private detailId: number = 0;

  aboutToAppear(): void {
    this.detailId = this.readId();
    if (this.detailId === 0) {
      Toast.show('缺少试卷参数');
      router.back();
      return;
    }
    this.loadDetail();
  }

  private readId(): number {
    try {
      const params = router.getParams() as IdParams;
      const value: number | undefined = params.id;
      if (value === undefined) {
        return 0;
      }
      return Number(value);
    } catch (err) {
      return 0;
    }
  }

  private async loadDetail(): Promise<void> {
    try {
      const paper: PaperInfo = await Api.getPaper(this.detailId);
      this.title = paper.title;
      this.grade = paper.grade;
      this.subject = paper.subject;
      this.includeAnswer = paper.includeAnswer !== undefined && paper.includeAnswer === '1';
      this.totalScore = paper.totalScore === undefined ? 0 : paper.totalScore;
      this.questionCount = paper.questionCount === undefined ? 0 : paper.questionCount;
      this.questions = paper.questions === undefined ? [] : paper.questions;
    } catch (err) {
      const error = err as Error;
      Toast.show(error.message.length > 0 ? error.message : '加载试卷失败');
    } finally {
      this.loading = false;
    }
  }

  /** 试卷明细里的题目内容挂在 question 字段下 */
  private qContent(item: PaperQuestionItem): string {
    return item.question === undefined ? '' : item.question.content;
  }

  private qAnswer(item: PaperQuestionItem): string {
    return item.question === undefined ? '' : item.question.answer;
  }

  private qAnalysis(item: PaperQuestionItem): string {
    return item.question === undefined ? '' : item.question.analysis;
  }

  /** 下载到应用缓存目录后拉起系统分享 */
  private async download(format: string): Promise<void> {
    if (this.downloading) {
      return;
    }
    this.downloading = true;
    try {
      const context = getContext(this) as common.UIAbilityContext;
      const buffer: ArrayBuffer = await Api.downloadPaper(this.detailId, format);
      const isPdf: boolean = format === 'pdf';
      const ext: string = isPdf ? '.pdf' : '.docx';
      const fileName: string = 'paper_' + this.detailId + '_' + Date.now() + ext;
      const filePath: string = FileUtil.buildCachePath(context, fileName);
      FileUtil.saveArrayBuffer(filePath, buffer);
      await ShareUtil.shareFile(context, filePath, this.title + ext, isPdf);
    } catch (err) {
      const error = err as Error;
      Toast.show(error.message.length > 0 ? error.message : '下载失败');
    } finally {
      this.downloading = false;
    }
  }

  private confirmDelete(): void {
    AlertDialog.show({
      title: '删除试卷',
      message: '确定删除这份试卷吗？删除后不可恢复。',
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
          this.doDelete();
        }
      }
    });
  }

  private async doDelete(): Promise<void> {
    try {
      await Api.deletePapers(String(this.detailId));
      Toast.show('已删除');
      router.back();
    } catch (err) {
      const error = err as Error;
      Toast.show(error.message.length > 0 ? error.message : '删除失败');
    }
  }

  @Builder
  headerBar() {
    Row({ space: 6 }) {
      Text('‹')
        .fontSize(28)
        .fontColor(Theme.TEXT)
        .padding({ left: 6, right: 6 })
        .onClick(() => {
          router.back();
        })
      Text('试卷详情')
        .fontSize(17)
        .fontWeight(FontWeight.Bold)
        .fontColor(Theme.TEXT)
        .layoutWeight(1)
      Text('删除')
        .fontSize(13)
        .fontColor(Theme.DANGER)
        .padding(8)
        .onClick(() => {
          this.confirmDelete();
        })
    }
    .width('100%')
    .padding({ left: 8, right: 10, top: 6, bottom: 6 })
    .alignItems(VerticalAlign.Center)
  }

  @Builder
  infoSection() {
    Column({ space: 8 }) {
      Text(this.title)
        .width('100%')
        .fontSize(17)
        .fontWeight(FontWeight.Bold)
        .fontColor(Theme.TEXT)

      Row({ space: 10 }) {
        Text(this.grade)
          .fontSize(11)
          .fontColor(Theme.PRIMARY)
          .backgroundColor(Theme.PRIMARY_LIGHT)
          .borderRadius(8)
          .padding({ left: 8, right: 8, top: 2, bottom: 2 })
        Text(this.subject)
          .fontSize(11)
          .fontColor(Theme.TEXT_SUB)
        Text('共 ' + this.questionCount + ' 题')
          .fontSize(11)
          .fontColor(Theme.TEXT_SUB)
        Text('总分 ' + this.totalScore)
          .fontSize(11)
          .fontColor(Theme.TEXT_SUB)
        Text(this.includeAnswer ? '含答案' : '不含答案')
          .fontSize(11)
          .fontColor(Theme.TEXT_WEAK)
      }
      .width('100%')
    }
    .width('100%')
    .alignItems(HorizontalAlign.Start)
    .padding(14)
    .backgroundColor(Theme.CARD)
    .borderRadius(Theme.RADIUS)
  }

  @Builder
  questionItem(item: PaperQuestionItem, index: number) {
    Column({ space: 6 }) {
      Row({ space: 8 }) {
        Text('第 ' + (index + 1) + ' 题')
          .fontSize(12)
          .fontColor(Theme.PRIMARY)
        Blank()
        Text(item.score + ' 分')
          .fontSize(11)
          .fontColor(Theme.TEXT_SUB)
      }
      .width('100%')

      Text(this.qContent(item))
        .width('100%')
        .fontSize(13)
        .lineHeight(21)
        .fontColor(Theme.TEXT)

      if (this.includeAnswer && this.qAnswer(item).length > 0) {
        Text('答案：' + this.qAnswer(item))
          .width('100%')
          .fontSize(12)
          .lineHeight(20)
          .fontColor(Theme.TEXT_SUB)
      }
      if (this.includeAnswer && this.qAnalysis(item).length > 0) {
        Text('解析：' + this.qAnalysis(item))
          .width('100%')
          .fontSize(12)
          .lineHeight(20)
          .fontColor(Theme.TEXT_WEAK)
      }
    }
    .width('100%')
    .alignItems(HorizontalAlign.Start)
    .padding(12)
    .backgroundColor(Theme.CARD)
    .borderRadius(Theme.RADIUS)
  }

  build() {
    Column() {
      this.headerBar()

      if (this.loading) {
        Column() {
          LoadingProgress()
            .width(36)
            .height(36)
            .color(Theme.PRIMARY)
        }
        .width('100%')
        .layoutWeight(1)
        .justifyContent(FlexAlign.Center)
      } else {
        Scroll() {
          Column({ space: 12 }) {
            this.infoSection()
            if (this.questions.length === 0) {
              Column() {
                Text('暂无题目明细')
                  .fontSize(13)
                  .fontColor(Theme.TEXT_WEAK)
              }
              .width('100%')
              .height(120)
              .justifyContent(FlexAlign.Center)
              .backgroundColor(Theme.CARD)
              .borderRadius(Theme.RADIUS)
            } else {
              ForEach(this.questions, (item: PaperQuestionItem, index: number) => {
                this.questionItem(item, index)
              }, (item: PaperQuestionItem, index: number) => 'paper-q-' + index)
            }
          }
          .width('100%')
          .padding({ left: 16, right: 16, top: 4, bottom: 16 })
        }
        .width('100%')
        .layoutWeight(1)
        .scrollBar(BarState.Off)

        Row({ space: 10 }) {
          Button(this.downloading ? '处理中…' : '下载 PDF')
            .layoutWeight(1)
            .height(44)
            .fontSize(14)
            .fontColor(Theme.PRIMARY)
            .backgroundColor(Theme.PRIMARY_LIGHT)
            .borderRadius(22)
            .enabled(!this.downloading)
            .onClick(() => {
              this.download('pdf');
            })
          Button(this.downloading ? '处理中…' : '下载 Word')
            .layoutWeight(1)
            .height(44)
            .fontSize(14)
            .fontColor(Color.White)
            .backgroundColor(Theme.PRIMARY)
            .borderRadius(22)
            .enabled(!this.downloading)
            .onClick(() => {
              this.download('word');
            })
        }
        .width('100%')
        .padding({ left: 16, right: 16, top: 10, bottom: 14 })
        .backgroundColor(Theme.CARD)
        .borderRadius({ topLeft: 20, topRight: 20 })
      }
    }
    .width('100%')
    .height('100%')
    .backgroundColor(Theme.BG)
  }
}
