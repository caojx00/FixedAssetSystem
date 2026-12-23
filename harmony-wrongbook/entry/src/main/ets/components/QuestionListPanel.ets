import { router } from '@kit.ArkUI';
import { AppConfig } from '../common/constants/AppConfig';
import { GRADE_FILTER_OPTIONS, SUBJECT_FILTER_OPTIONS } from '../common/constants/Options';
import { Theme } from '../common/constants/Theme';
import { QuestionItem, QuestionListResponse } from '../common/model/Types';
import { Api } from '../common/net/Api';
import { PaperDraftStore } from '../common/store/PaperDraftStore';
import { UrlUtil } from '../common/utils/UrlUtil';
import { Toast } from '../common/utils/Toast';
import { TagSelector } from './TagSelector';

/** 首页「错题本」面板：按年级/科目筛选 + 关键字搜索 + 分页 + 勾选去组卷 */
@Component
export struct QuestionListPanel {
  @State list: QuestionItem[] = [];
  @State pageNum: number = 0;
  @State total: number = 0;
  @State hasMore: boolean = true;
  @State loading: boolean = false;
  @State keyword: string = '';
  @State grade: string = GRADE_FILTER_OPTIONS[0];
  @State subject: string = SUBJECT_FILTER_OPTIONS[0];
  /** 已勾选题目，跨分页保留 */
  @State selectedItems: QuestionItem[] = [];
  /** 首页在页面显示或切换 tab 时递增，用于刷新列表 */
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
    const gradeValue: string = this.grade === GRADE_FILTER_OPTIONS[0] ? '' : this.grade;
    const subjectValue: string = this.subject === SUBJECT_FILTER_OPTIONS[0] ? '' : this.subject;
    try {
      const res: QuestionListResponse = await Api.listQuestions(targetPage, AppConfig.PAGE_SIZE,
        gradeValue, subjectValue, this.keyword.trim());
      const rows: QuestionItem[] = res.rows === undefined ? [] : res.rows;
      const total: number = res.total === undefined ? 0 : res.total;
      if (reset) {
        this.list = rows;
        this.selectedItems = [];
      } else {
        this.list = this.list.concat(rows);
      }
      this.pageNum = targetPage;
      this.total = total;
      this.hasMore = rows.length > 0 && this.list.length < total;
    } catch (err) {
      const error = err as Error;
      Toast.show(error.message.length > 0 ? error.message : '加载错题失败');
      if (reset) {
        this.list = [];
        this.total = 0;
        this.hasMore = false;
      }
    } finally {
      this.loading = false;
    }
  }

  private isSelected(id: number): boolean {
    return this.selectedItems.some((item: QuestionItem) => item.questionId === id);
  }

  private toggleSelect(item: QuestionItem): void {
    if (this.isSelected(item.questionId)) {
      this.selectedItems = this.selectedItems.filter((row: QuestionItem) => row.questionId !== item.questionId);
      return;
    }
    const next: QuestionItem[] = this.selectedItems.slice();
    next.push(item);
    this.selectedItems = next;
  }

  /** 新数据一般不在端上填题干，空题干时给占位提示 */
  private displayContent(item: QuestionItem): string {
    return item.content.length > 0 ? item.content : '（未填写题干，可在后台补充）';
  }

  private thumbUrl(item: QuestionItem): string {
    const clean: string = item.cleanImage === undefined ? '' : item.cleanImage;
    const original: string = item.originalImage === undefined ? '' : item.originalImage;
    return clean.length > 0 ? UrlUtil.toImageUrl(clean) : UrlUtil.toImageUrl(original);
  }

  private openDetail(item: QuestionItem): void {
    const params: Record<string, number> = { 'id': item.questionId };
    router.pushUrl({ url: 'pages/QuestionDetail', params: params });
  }

  private goCreatePaper(): void {
    if (this.selectedItems.length === 0) {
      Toast.show('请先勾选需要组卷的题目');
      return;
    }
    PaperDraftStore.questions = this.selectedItems;
    PaperDraftStore.grade = this.grade === GRADE_FILTER_OPTIONS[0] ? '' : this.grade;
    PaperDraftStore.subject = this.subject === SUBJECT_FILTER_OPTIONS[0] ? '' : this.subject;
    router.pushUrl({ url: 'pages/PaperCreate' });
  }

  @Builder
  filterArea() {
    Column({ space: 6 }) {
      Row({ space: 8 }) {
        TextInput({ placeholder: '搜索题干关键字' })
          .layoutWeight(1)
          .height(38)
          .fontSize(13)
          .backgroundColor(Theme.BG)
          .borderRadius(19)
          .padding({ left: 14, right: 14 })
          .onChange((value: string) => {
            this.keyword = value;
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
      .padding({ left: 16, right: 16 })

      TagSelector({
        options: GRADE_FILTER_OPTIONS,
        selected: this.grade,
        onSelect: (value: string) => {
          this.grade = value;
          this.reload();
        }
      })

      TagSelector({
        options: SUBJECT_FILTER_OPTIONS,
        selected: this.subject,
        onSelect: (value: string) => {
          this.subject = value;
          this.reload();
        }
      })
    }
    .width('100%')
    .margin({ top: 8, bottom: 6 })
  }

  @Builder
  emptyView() {
    Column({ space: 8 }) {
      Text('还没有符合条件的错题')
        .fontSize(14)
        .fontColor(Theme.TEXT_SUB)
      Text('可以去「拍照」页上传一张试卷')
        .fontSize(12)
        .fontColor(Theme.TEXT_WEAK)
    }
    .width('100%')
    .layoutWeight(1)
    .justifyContent(FlexAlign.Center)
  }

  @Builder
  questionItem(item: QuestionItem) {
    Row({ space: 10 }) {
      Checkbox()
        .select(this.isSelected(item.questionId))
        .selectedColor(Theme.PRIMARY)
        .width(20)
        .height(20)
        .onChange(() => {
          this.toggleSelect(item);
        })

      Row({ space: 10 }) {
        Image(this.thumbUrl(item))
          .width(64)
          .height(64)
          .borderRadius(8)
          .objectFit(ImageFit.Cover)
          .backgroundColor(Theme.IMAGE_BG)

        Column({ space: 5 }) {
          Text(this.displayContent(item))
            .width('100%')
            .fontSize(13)
            .fontColor(item.content.length > 0 ? Theme.TEXT : Theme.TEXT_WEAK)
            .maxLines(2)
            .textOverflow({ overflow: TextOverflow.Ellipsis })

          Row({ space: 6 }) {
            Text(item.grade)
              .fontSize(10)
              .fontColor(Theme.TEXT_SUB)
            Text(item.subject)
              .fontSize(10)
              .fontColor(Theme.TEXT_SUB)
            Text(item.questionType)
              .fontSize(10)
              .fontColor(Theme.PRIMARY)
            Text(item.difficulty)
              .fontSize(10)
              .fontColor(Theme.TEXT_WEAK)
          }
        }
        .layoutWeight(1)
        .alignItems(HorizontalAlign.Start)
      }
      .layoutWeight(1)
      .padding({ top: 10, bottom: 10 })
      .onClick(() => {
        this.openDetail(item);
      })
    }
    .width('100%')
    .padding({ left: 12, right: 14 })
    .backgroundColor(Theme.CARD)
    .borderRadius(Theme.RADIUS)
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

  @Builder
  bottomBar() {
    Row({ space: 12 }) {
      Column({ space: 2 }) {
        Text('已选 ' + this.selectedItems.length + ' 题')
          .fontSize(13)
          .fontColor(Theme.TEXT)
        Text('共 ' + this.total + ' 题')
          .fontSize(11)
          .fontColor(Theme.TEXT_SUB)
      }
      .alignItems(HorizontalAlign.Start)
      .layoutWeight(1)

      Text('清空')
        .fontSize(13)
        .fontColor(Theme.TEXT_SUB)
        .padding(8)
        .onClick(() => {
          this.selectedItems = [];
        })

      Button('去组卷')
        .height(40)
        .fontSize(14)
        .fontWeight(FontWeight.Medium)
        .fontColor(Color.White)
        .backgroundColor(Theme.PRIMARY)
        .borderRadius(20)
        .padding({ left: 18, right: 18 })
        .onClick(() => {
          this.goCreatePaper();
        })
    }
    .width('100%')
    .padding({ left: 16, right: 16, top: 8, bottom: 10 })
    .backgroundColor(Theme.CARD)
    .borderRadius({ topLeft: 16, topRight: 16 })
    .alignItems(VerticalAlign.Center)
  }

  build() {
    Column() {
      this.filterArea()

      if (this.list.length === 0 && !this.loading) {
        this.emptyView()
      } else {
        List({ space: 10 }) {
          ForEach(this.list, (item: QuestionItem) => {
            ListItem() {
              this.questionItem(item)
            }
          }, (item: QuestionItem) => 'question-' + item.questionId)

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

      if (this.selectedItems.length > 0) {
        this.bottomBar()
      }
    }
    .width('100%')
    .height('100%')
    .backgroundColor(Theme.BG)
  }
}
