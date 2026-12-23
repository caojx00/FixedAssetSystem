import { router } from '@kit.ArkUI';
import { DIFFICULTY_OPTIONS, QUESTION_TYPE_OPTIONS } from '../common/constants/Options';
import { Theme } from '../common/constants/Theme';
import { IdParams, QuestionItem, QuestionUpdateBody } from '../common/model/Types';
import { Api } from '../common/net/Api';
import { UrlUtil } from '../common/utils/UrlUtil';
import { Toast } from '../common/utils/Toast';

/** 错题详情：图片对比 + 题干/答案/解析，支持编辑与删除 */
@Entry
@Component
struct QuestionDetailPage {
  @State loading: boolean = true;
  @State saving: boolean = false;
  @State editing: boolean = false;
  @State grade: string = '';
  @State subject: string = '';
  @State content: string = '';
  @State answer: string = '';
  @State analysis: string = '';
  @State questionType: string = '';
  @State difficulty: string = '';
  @State originalUrl: string = '';
  @State cleanUrl: string = '';
  private detailId: number = 0;
  private photoId: number = 0;
  private originalPath: string = '';
  private cleanPath: string = '';

  aboutToAppear(): void {
    this.detailId = this.readId();
    if (this.detailId === 0) {
      Toast.show('缺少题目参数');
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
      const item: QuestionItem = await Api.getQuestion(this.detailId);
      this.grade = item.grade;
      this.subject = item.subject;
      this.content = item.content;
      this.answer = item.answer;
      this.analysis = item.analysis;
      this.questionType = item.questionType;
      this.difficulty = item.difficulty;
      this.originalPath = item.originalImage === undefined ? '' : item.originalImage;
      this.cleanPath = item.cleanImage === undefined ? '' : item.cleanImage;
      this.originalUrl = UrlUtil.toImageUrl(this.originalPath);
      this.cleanUrl = this.cleanPath.length > 0 ? UrlUtil.toImageUrl(this.cleanPath) : '';
      this.photoId = item.photoId === undefined ? 0 : item.photoId;
    } catch (err) {
      const error = err as Error;
      Toast.show(error.message.length > 0 ? error.message : '加载题目失败');
    } finally {
      this.loading = false;
    }
  }

  private async save(): Promise<void> {
    if (this.content.trim().length === 0) {
      Toast.show('题干不能为空');
      return;
    }
    const body: QuestionUpdateBody = {
      questionId: this.detailId,
      grade: this.grade,
      subject: this.subject,
      content: this.content,
      answer: this.answer,
      analysis: this.analysis,
      questionType: this.questionType,
      difficulty: this.difficulty,
      originalImage: this.originalPath,
      cleanImage: this.cleanPath,
      photoId: this.photoId
    };
    this.saving = true;
    try {
      await Api.updateQuestion(body);
      Toast.show('已保存');
      this.editing = false;
    } catch (err) {
      const error = err as Error;
      Toast.show(error.message.length > 0 ? error.message : '保存失败');
    } finally {
      this.saving = false;
    }
  }

  private confirmDelete(): void {
    AlertDialog.show({
      title: '删除错题',
      message: '确定删除这道错题吗？删除后不可恢复。',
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
      await Api.deleteQuestions(String(this.detailId));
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

      Text('错题详情')
        .fontSize(17)
        .fontWeight(FontWeight.Bold)
        .fontColor(Theme.TEXT)
        .layoutWeight(1)

      if (this.loading) {
        Text('')
      } else if (this.editing) {
        Text('取消')
          .fontSize(13)
          .fontColor(Theme.TEXT_SUB)
          .padding(8)
          .onClick(() => {
            this.editing = false;
          })
        Text(this.saving ? '保存中…' : '保存')
          .fontSize(13)
          .fontColor(Theme.PRIMARY)
          .padding(8)
          .onClick(() => {
            this.save();
          })
      } else {
        Text('编辑')
          .fontSize(13)
          .fontColor(Theme.PRIMARY)
          .padding(8)
          .onClick(() => {
            this.editing = true;
          })
      }
    }
    .width('100%')
    .padding({ left: 8, right: 10, top: 6, bottom: 6 })
    .alignItems(VerticalAlign.Center)
  }

  @Builder
  imageSection() {
    Column({ space: 8 }) {
      Row({ space: 8 }) {
        Column({ space: 4 }) {
          if (this.originalUrl.length > 0) {
            Image(this.originalUrl)
              .width('100%')
              .height(200)
              .objectFit(ImageFit.Contain)
              .backgroundColor(Theme.IMAGE_BG)
              .borderRadius(8)
          } else {
            Column() {
              Text('无原图')
                .fontSize(12)
                .fontColor(Theme.TEXT_WEAK)
            }
            .width('100%')
            .height(120)
            .justifyContent(FlexAlign.Center)
            .backgroundColor(Theme.IMAGE_BG)
            .borderRadius(8)
          }
          Text('原图（带笔迹）')
            .fontSize(10)
            .fontColor(Theme.TEXT_SUB)
        }
        .layoutWeight(1)

        if (this.cleanUrl.length > 0) {
          Column({ space: 4 }) {
            Image(this.cleanUrl)
              .width('100%')
              .height(200)
              .objectFit(ImageFit.Contain)
              .backgroundColor(Theme.IMAGE_BG)
              .borderRadius(8)
            Text('去手写')
              .fontSize(10)
              .fontColor(Theme.TEXT_SUB)
          }
          .layoutWeight(1)
        }
      }
      .width('100%')
      .alignItems(VerticalAlign.Top)
    }
    .width('100%')
    .padding(14)
    .backgroundColor(Theme.CARD)
    .borderRadius(Theme.RADIUS)
  }

  @Builder
  contentSection() {
    Column({ space: 8 }) {
      Text('题干')
        .fontSize(12)
        .fontColor(Theme.TEXT_SUB)
      if (this.editing) {
        TextArea({ placeholder: '请输入题干', text: this.content })
          .width('100%')
          .height(120)
          .fontSize(14)
          .backgroundColor(Theme.BG)
          .borderRadius(10)
          .padding(10)
          .onChange((value: string) => {
            this.content = value;
          })
      } else {
        Text(this.content.length > 0 ? this.content : '暂无题干，可点右上角「编辑」补充')
          .width('100%')
          .fontSize(15)
          .lineHeight(24)
          .fontColor(this.content.length > 0 ? Theme.TEXT : Theme.TEXT_WEAK)
      }
    }
    .width('100%')
    .alignItems(HorizontalAlign.Start)
    .padding(14)
    .backgroundColor(Theme.CARD)
    .borderRadius(Theme.RADIUS)
  }

  @Builder
  answerSection() {
    Column({ space: 8 }) {
      Text('答案')
        .fontSize(12)
        .fontColor(Theme.TEXT_SUB)
      if (this.editing) {
        TextArea({ placeholder: '请输入答案', text: this.answer })
          .width('100%')
          .height(80)
          .fontSize(14)
          .backgroundColor(Theme.BG)
          .borderRadius(10)
          .padding(10)
          .onChange((value: string) => {
            this.answer = value;
          })
      } else {
        Text(this.answer.length > 0 ? this.answer : '暂无答案')
          .width('100%')
          .fontSize(14)
          .lineHeight(22)
          .fontColor(this.answer.length > 0 ? Theme.TEXT : Theme.TEXT_WEAK)
      }
    }
    .width('100%')
    .alignItems(HorizontalAlign.Start)
    .padding(14)
    .backgroundColor(Theme.CARD)
    .borderRadius(Theme.RADIUS)
  }

  @Builder
  analysisSection() {
    Column({ space: 8 }) {
      Text('解析')
        .fontSize(12)
        .fontColor(Theme.TEXT_SUB)
      if (this.editing) {
        TextArea({ placeholder: '请输入解析', text: this.analysis })
          .width('100%')
          .height(80)
          .fontSize(14)
          .backgroundColor(Theme.BG)
          .borderRadius(10)
          .padding(10)
          .onChange((value: string) => {
            this.analysis = value;
          })
      } else {
        Text(this.analysis.length > 0 ? this.analysis : '暂无解析')
          .width('100%')
          .fontSize(14)
          .lineHeight(22)
          .fontColor(this.analysis.length > 0 ? Theme.TEXT : Theme.TEXT_WEAK)
      }
    }
    .width('100%')
    .alignItems(HorizontalAlign.Start)
    .padding(14)
    .backgroundColor(Theme.CARD)
    .borderRadius(Theme.RADIUS)
  }

  @Builder
  editTagsSection() {
    Column({ space: 8 }) {
      Text('题型')
        .fontSize(11)
        .fontColor(Theme.TEXT_SUB)
      Row({ space: 6 }) {
        ForEach(QUESTION_TYPE_OPTIONS, (item: string) => {
          Text(item)
            .fontSize(12)
            .fontColor(this.questionType === item ? Color.White : Theme.TEXT_SUB)
            .backgroundColor(this.questionType === item ? Theme.PRIMARY : Theme.BG)
            .borderRadius(12)
            .padding({ left: 10, right: 10, top: 4, bottom: 4 })
            .onClick(() => {
              this.questionType = item;
            })
        }, (item: string) => 'detail-type-' + item)
      }
      .width('100%')

      Text('难度')
        .fontSize(11)
        .fontColor(Theme.TEXT_SUB)
      Row({ space: 6 }) {
        ForEach(DIFFICULTY_OPTIONS, (item: string) => {
          Text(item)
            .fontSize(12)
            .fontColor(this.difficulty === item ? Color.White : Theme.TEXT_SUB)
            .backgroundColor(this.difficulty === item ? Theme.PRIMARY : Theme.BG)
            .borderRadius(12)
            .padding({ left: 10, right: 10, top: 4, bottom: 4 })
            .onClick(() => {
              this.difficulty = item;
            })
        }, (item: string) => 'detail-level-' + item)
      }
      .width('100%')
    }
    .width('100%')
    .alignItems(HorizontalAlign.Start)
    .padding(14)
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
            Row({ space: 8 }) {
              Text(this.grade)
                .fontSize(11)
                .fontColor(Theme.PRIMARY)
                .backgroundColor(Theme.PRIMARY_LIGHT)
                .borderRadius(8)
                .padding({ left: 8, right: 8, top: 2, bottom: 2 })
              Text(this.subject)
                .fontSize(11)
                .fontColor(Theme.TEXT_SUB)
              Text(this.questionType)
                .fontSize(11)
                .fontColor(Theme.TEXT_SUB)
              Text(this.difficulty)
                .fontSize(11)
                .fontColor(Theme.TEXT_WEAK)
            }
            .width('100%')
            .padding({ left: 16, right: 16 })

            Column({ space: 12 }) {
              this.imageSection()
              this.contentSection()
              this.answerSection()
              this.analysisSection()
              if (this.editing) {
                this.editTagsSection()
              }
            }
            .width('100%')
            .padding({ left: 16, right: 16 })

            if (!this.editing) {
              Text('删除这道错题')
                .width('100%')
                .height(44)
                .textAlign(TextAlign.Center)
                .fontSize(14)
                .fontColor(Theme.DANGER)
                .backgroundColor(Theme.CARD)
                .borderRadius(22)
                .margin({ top: 4, bottom: 16 })
                .onClick(() => {
                  this.confirmDelete();
                })
            }
          }
          .width('100%')
          .padding({ top: 6, bottom: 16 })
        }
        .width('100%')
        .layoutWeight(1)
        .scrollBar(BarState.Off)
      }
    }
    .width('100%')
    .height('100%')
    .backgroundColor(Theme.BG)
  }
}
