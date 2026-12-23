import { router } from '@kit.ArkUI';
import {
  DIFFICULTY_DEFAULT,
  DIFFICULTY_OPTIONS,
  QUESTION_TYPE_DEFAULT,
  QUESTION_TYPE_OPTIONS
} from '../common/constants/Options';
import { Theme } from '../common/constants/Theme';
import { BlockItem, QuestionSaveBody } from '../common/model/Types';
import { Api } from '../common/net/Api';
import { SessionStore } from '../common/store/SessionStore';
import { UrlUtil } from '../common/utils/UrlUtil';
import { Toast } from '../common/utils/Toast';

@Entry
@Component
struct SplitResultPage {
  @State blocks: BlockItem[] = [];
  /** 每题是否勾选 */
  @State selected: boolean[] = [];
  /** 每题答案与解析面板是否展开 */
  @State expanded: boolean[] = [];
  /** 识别文本是否展开全文 */
  @State textOpen: boolean[] = [];
  @State answers: string[] = [];
  @State analyses: string[] = [];
  @State questionTypes: string[] = [];
  @State difficulties: string[] = [];
  /** 每题去手写后的图片路径，空串表示未处理 */
  @State cleanImages: string[] = [];
  @State deHandwritingBusy: boolean = false;
  @State saving: boolean = false;

  private grade: string = '';
  private subject: string = '';
  private photoId: number = 0;

  aboutToAppear(): void {
    const blocks: BlockItem[] = SessionStore.blocks;
    this.grade = SessionStore.grade;
    this.subject = SessionStore.subject;
    this.photoId = SessionStore.photoId;

    const initSelected: boolean[] = [];
    const initExpanded: boolean[] = [];
    const initTextOpen: boolean[] = [];
    const initAnswers: string[] = [];
    const initAnalyses: string[] = [];
    const initTypes: string[] = [];
    const initLevels: string[] = [];
    const initCleans: string[] = [];

    for (let i = 0; i < blocks.length; i++) {
      initSelected.push(true);
      initExpanded.push(false);
      initTextOpen.push(false);
      initAnswers.push('');
      initAnalyses.push('');
      initTypes.push(QUESTION_TYPE_DEFAULT);
      initLevels.push(DIFFICULTY_DEFAULT);
      initCleans.push('');
    }

    this.blocks = blocks;
    this.selected = initSelected;
    this.expanded = initExpanded;
    this.textOpen = initTextOpen;
    this.answers = initAnswers;
    this.analyses = initAnalyses;
    this.questionTypes = initTypes;
    this.difficulties = initLevels;
    this.cleanImages = initCleans;
  }

  private selectedCount(): number {
    let count: number = 0;
    for (let i = 0; i < this.selected.length; i++) {
      if (this.selected[i]) {
        count++;
      }
    }
    return count;
  }

  private selectedIndexes(): number[] {
    const list: number[] = [];
    for (let i = 0; i < this.selected.length; i++) {
      if (this.selected[i]) {
        list.push(i);
      }
    }
    return list;
  }

  private allSelected(): boolean {
    if (this.blocks.length === 0) {
      return false;
    }
    for (let i = 0; i < this.selected.length; i++) {
      if (!this.selected[i]) {
        return false;
      }
    }
    return true;
  }

  private toggleAll(): void {
    const target: boolean = !this.allSelected();
    for (let i = 0; i < this.selected.length; i++) {
      this.selected[i] = target;
    }
  }

  /** 按题块宽高计算展示比例，避免图片拉伸 */
  private aspectOf(index: number): number {
    const block: BlockItem = this.blocks[index];
    if (block.width <= 0 || block.height <= 0) {
      return 1.4;
    }
    const ratio: number = block.width / block.height;
    if (ratio < 0.5) {
      return 0.5;
    }
    if (ratio > 3) {
      return 3;
    }
    return ratio;
  }

  private async doDeHandwriting(): Promise<void> {
    const targets: number[] = this.selectedIndexes();
    if (targets.length === 0) {
      Toast.show('请先勾选需要处理的题目');
      return;
    }

    this.deHandwritingBusy = true;
    let done: number = 0;
    try {
      for (let i = 0; i < targets.length; i++) {
        const index: number = targets[i];
        const cleanPath: string = await Api.deHandwriting(this.blocks[index].imagePath);
        this.cleanImages[index] = cleanPath;
        done++;
      }
      Toast.show('去手写完成，共 ' + done + ' 题');
    } catch (err) {
      const error = err as Error;
      const message: string = error.message.length > 0 ? error.message : '去手写失败';
      Toast.show(done > 0 ? message + '（已处理 ' + done + ' 题）' : message);
    } finally {
      this.deHandwritingBusy = false;
    }
  }

  private async doSave(): Promise<void> {
    const targets: number[] = this.selectedIndexes();
    if (targets.length === 0) {
      Toast.show('请先勾选需要保存的题目');
      return;
    }

    this.saving = true;
    let done: number = 0;
    try {
      for (let i = 0; i < targets.length; i++) {
        const index: number = targets[i];
        const block: BlockItem = this.blocks[index];
        const body: QuestionSaveBody = {
          grade: this.grade,
          subject: this.subject,
          content: block.text,
          answer: this.answers[index],
          analysis: this.analyses[index],
          questionType: this.questionTypes[index],
          difficulty: this.difficulties[index],
          originalImage: block.imagePath,
          cleanImage: this.cleanImages[index],
          photoId: this.photoId
        };
        await Api.saveQuestion(body);
        done++;
      }
      Toast.show('保存成功，共 ' + done + ' 题');
      this.showSavedDialog(done);
    } catch (err) {
      const error = err as Error;
      const message: string = error.message.length > 0 ? error.message : '保存失败';
      Toast.show(done > 0 ? message + '（已保存 ' + done + ' 题）' : message);
    } finally {
      this.saving = false;
    }
  }

  private showSavedDialog(count: number): void {
    AlertDialog.show({
      title: '保存成功',
      message: '已保存 ' + count + ' 道错题',
      autoCancel: false,
      primaryButton: {
        value: '继续拍下一张',
        action: () => {
          this.goNextPhoto();
        }
      },
      secondaryButton: {
        value: '留在本页',
        action: () => {
        }
      }
    });
  }

  /** 回到首页并清空本次会话，方便直接拍下一张 */
  private goNextPhoto(): void {
    SessionStore.finished = true;
    SessionStore.reset();
    router.back();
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

      Column({ space: 2 }) {
        Text('切题结果')
          .fontSize(17)
          .fontWeight(FontWeight.Bold)
          .fontColor(Theme.TEXT)
        Text(this.grade + ' · ' + this.subject + ' · 共 ' + this.blocks.length + ' 题')
          .fontSize(11)
          .fontColor(Theme.TEXT_SUB)
      }
      .alignItems(HorizontalAlign.Start)
      .layoutWeight(1)

      Text(this.allSelected() ? '取消全选' : '全选')
        .fontSize(13)
        .fontColor(Theme.PRIMARY)
        .padding(8)
        .onClick(() => {
          this.toggleAll();
        })
    }
    .width('100%')
    .padding({ left: 8, right: 10, top: 6, bottom: 6 })
    .alignItems(VerticalAlign.Center)
  }

  @Builder
  questionCard(index: number) {
    Column({ space: 10 }) {
      Row({ space: 8 }) {
        Checkbox()
          .select(this.selected[index])
          .selectedColor(Theme.PRIMARY)
          .width(20)
          .height(20)
          .onChange((value: boolean) => {
            this.selected[index] = value;
          })

        Text('第 ' + (index + 1) + ' 题')
          .fontSize(14)
          .fontWeight(FontWeight.Medium)
          .fontColor(Theme.TEXT)

        Blank()

        Text(this.questionTypes[index])
          .fontSize(11)
          .fontColor(Theme.PRIMARY)
          .backgroundColor(Theme.PRIMARY_LIGHT)
          .borderRadius(9)
          .padding({ left: 8, right: 8, top: 2, bottom: 2 })

        Text(this.difficulties[index])
          .fontSize(11)
          .fontColor(Theme.TEXT_SUB)
          .backgroundColor(Theme.BG)
          .borderRadius(9)
          .padding({ left: 8, right: 8, top: 2, bottom: 2 })
      }
      .width('100%')
      .alignItems(VerticalAlign.Center)

      if (this.cleanImages[index].length > 0) {
        Row({ space: 8 }) {
          Column({ space: 4 }) {
            Image(UrlUtil.toImageUrl(this.blocks[index].imagePath))
              .width('100%')
              .aspectRatio(this.aspectOf(index))
              .objectFit(ImageFit.Contain)
              .backgroundColor(Theme.IMAGE_BG)
              .borderRadius(8)
            Text('原图')
              .fontSize(10)
              .fontColor(Theme.TEXT_SUB)
          }
          .layoutWeight(1)

          Column({ space: 4 }) {
            Image(UrlUtil.toImageUrl(this.cleanImages[index]))
              .width('100%')
              .aspectRatio(this.aspectOf(index))
              .objectFit(ImageFit.Contain)
              .backgroundColor(Theme.IMAGE_BG)
              .borderRadius(8)
            Text('去手写')
              .fontSize(10)
              .fontColor(Theme.TEXT_SUB)
          }
          .layoutWeight(1)
        }
        .width('100%')
        .alignItems(VerticalAlign.Top)
      } else {
        Image(UrlUtil.toImageUrl(this.blocks[index].imagePath))
          .width('100%')
          .aspectRatio(this.aspectOf(index))
          .objectFit(ImageFit.Contain)
          .backgroundColor(Theme.IMAGE_BG)
          .borderRadius(8)
      }

      Text(this.blocks[index].text)
        .width('100%')
        .fontSize(13)
        .lineHeight(20)
        .fontColor(Theme.TEXT)
        .maxLines(this.textOpen[index] ? 30 : 4)
        .textOverflow({ overflow: TextOverflow.Ellipsis })

      if (this.blocks[index].text.length > 60) {
        Text(this.textOpen[index] ? '收起' : '展开全文')
          .fontSize(12)
          .fontColor(Theme.PRIMARY)
          .onClick(() => {
            this.textOpen[index] = !this.textOpen[index];
          })
      }

      Divider()
        .color(Theme.LINE)
        .strokeWidth(1)

      Row({ space: 6 }) {
        Text(this.expanded[index] ? '收起答案与解析' : '补充答案与解析')
          .fontSize(12)
          .fontColor(Theme.PRIMARY)
        Blank()
        if (this.cleanImages[index].length > 0) {
          Text('已去手写')
            .fontSize(11)
            .fontColor('#1FA97A')
        }
      }
      .width('100%')
      .onClick(() => {
        this.expanded[index] = !this.expanded[index];
      })

      if (this.expanded[index]) {
        TextArea({ placeholder: '答案（选填）' })
          .width('100%')
          .height(60)
          .fontSize(13)
          .backgroundColor(Theme.BG)
          .borderRadius(10)
          .padding(8)
          .onChange((value: string) => {
            this.answers[index] = value;
          })

        TextArea({ placeholder: '解析（选填）' })
          .width('100%')
          .height(60)
          .fontSize(13)
          .backgroundColor(Theme.BG)
          .borderRadius(10)
          .padding(8)
          .onChange((value: string) => {
            this.analyses[index] = value;
          })

        Text('题型')
          .fontSize(11)
          .fontColor(Theme.TEXT_SUB)
        Row({ space: 6 }) {
          ForEach(QUESTION_TYPE_OPTIONS, (item: string) => {
            Text(item)
              .fontSize(12)
              .fontColor(this.questionTypes[index] === item ? Color.White : Theme.TEXT_SUB)
              .backgroundColor(this.questionTypes[index] === item ? Theme.PRIMARY : Theme.BG)
              .borderRadius(12)
              .padding({ left: 10, right: 10, top: 4, bottom: 4 })
              .onClick(() => {
                this.questionTypes[index] = item;
              })
          }, (item: string) => 'type-' + index + '-' + item)
        }
        .width('100%')

        Text('难度')
          .fontSize(11)
          .fontColor(Theme.TEXT_SUB)
        Row({ space: 6 }) {
          ForEach(DIFFICULTY_OPTIONS, (item: string) => {
            Text(item)
              .fontSize(12)
              .fontColor(this.difficulties[index] === item ? Color.White : Theme.TEXT_SUB)
              .backgroundColor(this.difficulties[index] === item ? Theme.PRIMARY : Theme.BG)
              .borderRadius(12)
              .padding({ left: 10, right: 10, top: 4, bottom: 4 })
              .onClick(() => {
                this.difficulties[index] = item;
              })
          }, (item: string) => 'level-' + index + '-' + item)
        }
        .width('100%')
      }
    }
    .width('100%')
    .padding(14)
    .backgroundColor(Theme.CARD)
    .borderRadius(Theme.RADIUS)
    .opacity(this.selected[index] ? 1 : 0.55)
  }

  @Builder
  bottomBar() {
    Row({ space: 10 }) {
      Column({ space: 3 }) {
        Text('已选 ' + this.selectedCount() + ' / ' + this.blocks.length + ' 题')
          .fontSize(12)
          .fontColor(Theme.TEXT)
        Text(this.grade + ' · ' + this.subject)
          .fontSize(11)
          .fontColor(Theme.TEXT_SUB)
      }
      .alignItems(HorizontalAlign.Start)
      .layoutWeight(1)

      Button(this.deHandwritingBusy ? '处理中…' : '去手写')
        .height(42)
        .fontSize(14)
        .fontColor(Theme.PRIMARY)
        .backgroundColor(Theme.PRIMARY_LIGHT)
        .borderRadius(21)
        .padding({ left: 16, right: 16 })
        .enabled(this.selectedCount() > 0 && !this.deHandwritingBusy && !this.saving)
        .onClick(() => {
          this.doDeHandwriting();
        })

      Button(this.saving ? '保存中…' : '保存错题')
        .height(42)
        .fontSize(14)
        .fontWeight(FontWeight.Medium)
        .fontColor(Color.White)
        .backgroundColor(Theme.PRIMARY)
        .borderRadius(21)
        .padding({ left: 16, right: 16 })
        .enabled(this.selectedCount() > 0 && !this.saving && !this.deHandwritingBusy)
        .onClick(() => {
          this.doSave();
        })
    }
    .width('100%')
    .padding({ left: 16, right: 16, top: 10, bottom: 14 })
    .backgroundColor(Theme.CARD)
    .borderRadius({ topLeft: 20, topRight: 20 })
    .alignItems(VerticalAlign.Center)
  }

  build() {
    Column() {
      this.headerBar()

      Scroll() {
        Column({ space: 12 }) {
          ForEach(this.blocks, (block: BlockItem, index: number) => {
            this.questionCard(index)
          }, (block: BlockItem, index: number) => 'block-' + index)
        }
        .width('100%')
        .padding({ left: 16, right: 16, top: 4, bottom: 16 })
      }
      .width('100%')
      .layoutWeight(1)
      .scrollBar(BarState.Off)

      this.bottomBar()
    }
    .width('100%')
    .height('100%')
    .backgroundColor(Theme.BG)
  }
}
