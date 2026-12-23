import { router } from '@kit.ArkUI';
import { GRADE_OPTIONS, StageUtil } from '../common/constants/Options';
import { Theme } from '../common/constants/Theme';
import { PaperGenerateBody, PaperInfo, PaperQuestionInput, QuestionItem } from '../common/model/Types';
import { Api } from '../common/net/Api';
import { OptionsStore } from '../common/store/OptionsStore';
import { PaperDraftStore } from '../common/store/PaperDraftStore';
import { Toast } from '../common/utils/Toast';
import { TagSelector } from '../components/TagSelector';

/** 全局题间空白选项：标签与毫米值一一对应，默认「小」（10 毫米） */
const GAP_LABELS: string[] = ['无', '小', '中', '大'];
const GAP_VALUES: number[] = [0, 10, 20, 30];

/** 单题题间空白选项：-1 表示「默认」，跟随全局设置 */
const ITEM_GAP_LABELS: string[] = ['默认', '无', '小 10', '中 20', '大 30'];
const ITEM_GAP_VALUES: number[] = [-1, 0, 10, 20, 30];

/** 组卷：从错题本勾选的题目，调整顺序、逐题设分值后生成试卷 */
@Entry
@Component
struct PaperCreatePage {
  @State items: QuestionItem[] = [];
  @State scores: string[] = [];
  /** 每题题间空白（毫米），-1 表示跟随全局 questionGap */
  @State itemGaps: number[] = [];
  @State gradeOptions: string[] = GRADE_OPTIONS;
  @State subjectOptions: string[] = StageUtil.subjectsOfGrade(GRADE_OPTIONS[2]);
  @State title: string = '';
  @State grade: string = '';
  @State subject: string = '';
  @State includeAnswer: boolean = true;
  /** 题间空白（毫米），默认小 = 10 */
  @State questionGap: number = 10;
  @State submitting: boolean = false;
  /** 用户手动改过标题后不再自动补默认标题 */
  private titleEdited: boolean = false;

  aboutToAppear(): void {
    if (PaperDraftStore.isEmpty()) {
      Toast.show('请先在错题本勾选题目');
      router.back();
      return;
    }
    const items: QuestionItem[] = PaperDraftStore.questions.slice();
    const scores: string[] = [];
    const itemGaps: number[] = [];
    for (let i = 0; i < items.length; i++) {
      scores.push('5');
      itemGaps.push(-1);
    }
    this.items = items;
    this.scores = scores;
    this.itemGaps = itemGaps;
    this.grade = PaperDraftStore.grade.length > 0 ? PaperDraftStore.grade : GRADE_OPTIONS[2];
    this.subject = PaperDraftStore.subject;
    this.applySubjectOptions(true);
    this.title = this.autoTitle();
    this.loadOptions();
  }

  /** 空白选项文案，例如「小 10mm」，无空白时只显示「无」 */
  private gapLabel(index: number): string {
    const value: number = GAP_VALUES[index];
    return value > 0 ? GAP_LABELS[index] + ' ' + value + 'mm' : GAP_LABELS[index];
  }

  /** 单题空白的说明文案，「默认」时直接显示全局值 */
  private itemGapHint(index: number): string {
    const gap: number = this.itemGaps[index];
    if (gap < 0) {
      return '跟随全局 ' + this.questionGap + 'mm';
    }
    return gap > 0 ? gap + 'mm' : '无空白';
  }

  private setItemGap(index: number, gap: number): void {
    const itemGaps: number[] = this.itemGaps.slice();
    itemGaps[index] = gap;
    this.itemGaps = itemGaps;
  }

  private autoTitle(): string {
    return this.grade + this.subject + '错题练习';
  }

  /** 优先使用字典里的年级/科目，失败时用本地兜底列表 */
  private async loadOptions(): Promise<void> {
    await OptionsStore.ensureLoaded();
    const grades: string[] = OptionsStore.gradeOptions();
    if (grades.length > 0) {
      this.gradeOptions = grades;
    }
    if (this.gradeOptions.indexOf(this.grade) < 0) {
      this.grade = this.gradeOptions[0];
    }
    this.applySubjectOptions(true);
    if (!this.titleEdited) {
      this.title = this.autoTitle();
    }
  }

  /** 年级变化后重算科目；已选科目不在新集合里时清空（useDefault 为 true 时取学段默认科目） */
  private applySubjectOptions(useDefault: boolean): void {
    const subjects: string[] = OptionsStore.subjectsOfGrade(this.grade);
    this.subjectOptions = subjects;
    if (subjects.indexOf(this.subject) < 0) {
      this.subject = useDefault ? OptionsStore.defaultSubject(this.grade) : '';
    }
  }

  private onGradeSelected(grade: string): void {
    this.grade = grade;
    this.applySubjectOptions(false);
    if (!this.titleEdited) {
      this.title = this.autoTitle();
    }
  }

  private parseScore(text: string): number {
    const value: number = Number(text);
    if (Number.isNaN(value) || value <= 0) {
      return 0;
    }
    return value;
  }

  private totalScore(): number {
    let total: number = 0;
    for (let i = 0; i < this.scores.length; i++) {
      total += this.parseScore(this.scores[i]);
    }
    return total;
  }

  private move(index: number, offset: number): void {
    const target: number = index + offset;
    if (target < 0 || target >= this.items.length) {
      return;
    }
    const items: QuestionItem[] = this.items.slice();
    const item: QuestionItem = items[index];
    items[index] = items[target];
    items[target] = item;
    this.items = items;

    const scores: string[] = this.scores.slice();
    const score: string = scores[index];
    scores[index] = scores[target];
    scores[target] = score;
    this.scores = scores;

    const itemGaps: number[] = this.itemGaps.slice();
    const gap: number = itemGaps[index];
    itemGaps[index] = itemGaps[target];
    itemGaps[target] = gap;
    this.itemGaps = itemGaps;
  }

  private async generate(): Promise<void> {
    const title: string = this.title.trim();
    if (title.length === 0) {
      Toast.show('请填写试卷标题');
      return;
    }
    if (this.grade.length === 0 || this.subject.length === 0) {
      Toast.show('请选择年级和科目');
      return;
    }
    const questions: PaperQuestionInput[] = [];
    for (let i = 0; i < this.items.length; i++) {
      const score: number = this.parseScore(this.scores[i]);
      if (score <= 0) {
        Toast.show('第 ' + (i + 1) + ' 题的分值需大于 0');
        return;
      }
      const gap: number = this.itemGaps[i];
      if (gap < 0) {
        // 「默认」跟随全局，不传 gap
        questions.push({
          questionId: this.items[i].questionId,
          sortNo: i + 1,
          score: score
        });
      } else {
        questions.push({
          questionId: this.items[i].questionId,
          sortNo: i + 1,
          score: score,
          gap: gap
        });
      }
    }
    const body: PaperGenerateBody = {
      title: title,
      grade: this.grade,
      subject: this.subject,
      includeAnswer: this.includeAnswer ? '1' : '0',
      questionGap: this.questionGap,
      questions: questions
    };

    this.submitting = true;
    try {
      const paper: PaperInfo | null = await Api.generatePaper(body);
      PaperDraftStore.reset();
      if (paper === null || !(paper.paperId > 0)) {
        Toast.show('试卷已生成');
        router.back();
        return;
      }
      const params: Record<string, number> = { 'id': paper.paperId };
      Toast.show('试卷已生成');
      router.replaceUrl({ url: 'pages/PaperDetail', params: params });
    } catch (err) {
      const error = err as Error;
      Toast.show(error.message.length > 0 ? error.message : '生成试卷失败');
    } finally {
      this.submitting = false;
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
      Text('组卷')
        .fontSize(17)
        .fontWeight(FontWeight.Bold)
        .fontColor(Theme.TEXT)
        .layoutWeight(1)
      Text('共 ' + this.items.length + ' 题')
        .fontSize(12)
        .fontColor(Theme.TEXT_SUB)
        .padding({ right: 8 })
    }
    .width('100%')
    .padding({ left: 8, right: 10, top: 6, bottom: 6 })
    .alignItems(VerticalAlign.Center)
  }

  @Builder
  questionRow(index: number) {
    Column({ space: 6 }) {
      Row({ space: 10 }) {
        Column({ space: 4 }) {
          Row({ space: 6 }) {
            Text('第 ' + (index + 1) + ' 题')
              .fontSize(12)
              .fontColor(Theme.PRIMARY)
            Text('\u2191')
              .fontSize(13)
              .fontColor(index === 0 ? Theme.TEXT_WEAK : Theme.TEXT_SUB)
              .padding(4)
              .onClick(() => {
                this.move(index, -1);
              })
            Text('\u2193')
              .fontSize(13)
              .fontColor(index === this.items.length - 1 ? Theme.TEXT_WEAK : Theme.TEXT_SUB)
              .padding(4)
              .onClick(() => {
                this.move(index, 1);
              })
          }

          Text(this.items[index].content)
            .width('100%')
            .fontSize(13)
            .fontColor(Theme.TEXT)
            .maxLines(2)
            .textOverflow({ overflow: TextOverflow.Ellipsis })
        }
        .layoutWeight(1)
        .alignItems(HorizontalAlign.Start)

        TextInput({ text: this.scores[index] })
          .width(56)
          .height(36)
          .type(InputType.Number)
          .textAlign(TextAlign.Center)
          .fontSize(13)
          .backgroundColor(Theme.BG)
          .borderRadius(8)
          .onChange((value: string) => {
            this.scores[index] = value;
          })

        Text('分')
          .fontSize(11)
          .fontColor(Theme.TEXT_SUB)
      }
      .width('100%')
      .alignItems(VerticalAlign.Center)

      Divider()
        .color(Theme.LINE)
        .strokeWidth(1)
        .margin({ top: 2, bottom: 2 })

      Row() {
        Text('题间空白')
          .fontSize(11)
          .fontColor(Theme.TEXT_SUB)
        Text(this.itemGapHint(index))
          .fontSize(11)
          .fontColor(Theme.TEXT_WEAK)
          .layoutWeight(1)
          .textAlign(TextAlign.End)
      }
      .width('100%')

      Row({ space: 6 }) {
        ForEach(ITEM_GAP_VALUES, (value: number, idx: number) => {
          Text(ITEM_GAP_LABELS[idx])
            .layoutWeight(1)
            .height(28)
            .textAlign(TextAlign.Center)
            .fontSize(11)
            .fontColor(this.itemGaps[index] === value ? Color.White : Theme.TEXT_SUB)
            .backgroundColor(this.itemGaps[index] === value ? Theme.PRIMARY : Theme.BG)
            .borderRadius(14)
            .onClick(() => {
              this.setItemGap(index, value);
            })
        }, (value: number) => 'item-gap-' + value)
      }
      .width('100%')
    }
    .width('100%')
    .padding(12)
    .backgroundColor(Theme.CARD)
    .borderRadius(Theme.RADIUS)
    .alignItems(HorizontalAlign.Start)
  }

  build() {
    Column() {
      this.headerBar()

      Scroll() {
        Column({ space: 12 }) {
          Column({ space: 8 }) {
            Text('试卷标题')
              .fontSize(12)
              .fontColor(Theme.TEXT_SUB)
            TextInput({ placeholder: '请输入试卷标题', text: this.title })
              .width('100%')
              .height(42)
              .fontSize(14)
              .backgroundColor(Theme.BG)
              .borderRadius(10)
              .padding({ left: 12, right: 12 })
              .onChange((value: string) => {
                this.title = value;
                this.titleEdited = value.length > 0;
              })

            Row() {
              Text('附加答案')
                .fontSize(13)
                .fontColor(Theme.TEXT)
                .layoutWeight(1)
              Toggle({ type: ToggleType.Switch, isOn: this.includeAnswer })
                .selectedColor(Theme.PRIMARY)
                .onChange((value: boolean) => {
                  this.includeAnswer = value;
                })
            }
            .width('100%')
            .margin({ top: 4 })

            Divider()
              .color(Theme.LINE)
              .strokeWidth(1)
              .margin({ top: 6, bottom: 2 })

            Text('题间空白')
              .fontSize(12)
              .fontColor(Theme.TEXT_SUB)

            Row({ space: 8 }) {
              ForEach(GAP_VALUES, (value: number, index: number) => {
                Text(this.gapLabel(index))
                  .layoutWeight(1)
                  .height(34)
                  .textAlign(TextAlign.Center)
                  .fontSize(12)
                  .fontColor(this.questionGap === value ? Color.White : Theme.TEXT_SUB)
                  .backgroundColor(this.questionGap === value ? Theme.PRIMARY : Theme.BG)
                  .borderRadius(17)
                  .onClick(() => {
                    this.questionGap = value;
                  })
              }, (value: number) => 'gap-' + value)
            }
            .width('100%')

            Text('试卷按去手写图片排版，空白用于学生作答。')
              .fontSize(11)
              .fontColor(Theme.TEXT_WEAK)
          }
          .width('100%')
          .alignItems(HorizontalAlign.Start)
          .padding(14)
          .backgroundColor(Theme.CARD)
          .borderRadius(Theme.RADIUS)

          Column({ space: 6 }) {
            Text('年级')
              .fontSize(12)
              .fontColor(Theme.TEXT_SUB)
            TagSelector({
              options: this.gradeOptions,
              selected: this.grade,
              onSelect: (value: string) => {
                this.onGradeSelected(value);
              }
            })
            Text('科目')
              .fontSize(12)
              .fontColor(Theme.TEXT_SUB)
              .margin({ top: 4 })
            TagSelector({
              options: this.subjectOptions,
              selected: this.subject,
              onSelect: (value: string) => {
                this.subject = value;
              }
            })
          }
          .width('100%')
          .alignItems(HorizontalAlign.Start)
          .padding({ top: 10, bottom: 10 })
          .backgroundColor(Theme.CARD)
          .borderRadius(Theme.RADIUS)

          Column({ space: 10 }) {
            ForEach(this.items, (item: QuestionItem, index: number) => {
              this.questionRow(index)
            }, (item: QuestionItem, index: number) => 'create-' + index + '-' + item.questionId)
          }
          .width('100%')
          .padding({ bottom: 8 })
        }
        .width('100%')
        .padding({ left: 16, right: 16, top: 4, bottom: 16 })
      }
      .width('100%')
      .layoutWeight(1)
      .scrollBar(BarState.Off)

      Row({ space: 12 }) {
        Column({ space: 2 }) {
          Text('共 ' + this.items.length + ' 题')
            .fontSize(12)
            .fontColor(Theme.TEXT)
          Text('总分 ' + this.totalScore())
            .fontSize(11)
            .fontColor(Theme.TEXT_SUB)
        }
        .alignItems(HorizontalAlign.Start)
        .layoutWeight(1)

        Button(this.submitting ? '生成中…' : '生成试卷')
          .height(44)
          .fontSize(15)
          .fontWeight(FontWeight.Medium)
          .fontColor(Color.White)
          .backgroundColor(Theme.PRIMARY)
          .borderRadius(22)
          .padding({ left: 24, right: 24 })
          .enabled(!this.submitting)
          .onClick(() => {
            this.generate();
          })
      }
      .width('100%')
      .padding({ left: 16, right: 16, top: 10, bottom: 14 })
      .backgroundColor(Theme.CARD)
      .borderRadius({ topLeft: 20, topRight: 20 })
      .alignItems(VerticalAlign.Center)
    }
    .width('100%')
    .height('100%')
    .backgroundColor(Theme.BG)
  }
}
