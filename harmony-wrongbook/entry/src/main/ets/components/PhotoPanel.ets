import { router } from '@kit.ArkUI';
import { common } from '@kit.AbilityKit';
import { AppConfig } from '../common/constants/AppConfig';
import { GRADE_OPTIONS, StageUtil } from '../common/constants/Options';
import { Theme } from '../common/constants/Theme';
import { SplitData } from '../common/model/Types';
import { Api } from '../common/net/Api';
import { FilePart } from '../common/net/HttpClient';
import { OptionsStore } from '../common/store/OptionsStore';
import { SessionStore } from '../common/store/SessionStore';
import { ImageUtil, PickResult } from '../common/utils/ImageUtil';
import { Toast } from '../common/utils/Toast';
import { TagSelector } from './TagSelector';

/** 首页「拍照」面板：选年级科目 -> 拍照/相册 -> 上传切题 -> 结果页 */
@Component
export struct PhotoPanel {
  @State gradeOptions: string[] = GRADE_OPTIONS;
  @State subjectOptions: string[] = StageUtil.subjectsOfGrade(GRADE_OPTIONS[2]);
  @State grade: string = GRADE_OPTIONS[2];
  /** 默认取首个学段的第二个科目（数学），切年级后不在集合内会被清空 */
  @State subject: string = StageUtil.subjectsOfGrade(GRADE_OPTIONS[2])[1];
  /** 预览图地址（file:// 沙箱地址） */
  @State previewUri: string = '';
  @State uploading: boolean = false;
  /** 复制到缓存目录后的图片路径，上传时使用 */
  @State photoPath: string = '';
  /** 由首页在页面显示/切换 tab 时递增，用于清空上一张照片 */
  @Prop @Watch('onTick') tick: number = 0;

  aboutToAppear(): void {
    this.loadOptions();
  }

  /** 优先用字典选项，失败则用本地兜底 */
  private async loadOptions(): Promise<void> {
    await OptionsStore.ensureLoaded();
    const grades: string[] = OptionsStore.gradeOptions();
    if (grades.length > 0) {
      this.gradeOptions = grades;
    }
    if (this.gradeOptions.indexOf(this.grade) < 0) {
      this.grade = this.gradeOptions[0];
    }
    this.applySubjectOptions();
  }

  /** 年级变化后重算科目；已选科目不在新集合里就清空 */
  private applySubjectOptions(): void {
    const subjects: string[] = OptionsStore.subjectsOfGrade(this.grade);
    this.subjectOptions = subjects;
    if (subjects.indexOf(this.subject) < 0) {
      this.subject = '';
    }
  }

  private onGradeSelected(grade: string): void {
    this.grade = grade;
    this.applySubjectOptions();
  }

  private onTick(): void {
    if (SessionStore.finished) {
      SessionStore.finished = false;
      this.clearPhoto();
    }
  }

  private clearPhoto(): void {
    if (this.photoPath.length > 0) {
      ImageUtil.removeIfExists(this.photoPath);
      this.photoPath = '';
    }
    this.previewUri = '';
  }

  private canUpload(): boolean {
    return this.photoPath.length > 0 && !this.uploading;
  }

  private async openCamera(): Promise<void> {
    const context = getContext(this) as common.UIAbilityContext;
    try {
      const result: PickResult = await ImageUtil.takePhoto(context);
      if (result.cancel) {
        return;
      }
      this.loadPhoto(result.uri);
    } catch (err) {
      const error = err as Error;
      Toast.show(error.message.length > 0 ? '打开相机失败：' + error.message : '打开相机失败');
    }
  }

  private async openAlbum(): Promise<void> {
    try {
      const result: PickResult = await ImageUtil.pickFromAlbum();
      if (result.cancel) {
        return;
      }
      this.loadPhoto(result.uri);
    } catch (err) {
      const error = err as Error;
      Toast.show(error.message.length > 0 ? '打开相册失败：' + error.message : '打开相册失败');
    }
  }

  /** 把 Picker 的 uri 复制到应用缓存，得到可上传、可预览的本地路径 */
  private loadPhoto(srcUri: string): void {
    const context = getContext(this) as common.UIAbilityContext;
    try {
      const fileName: string = 'wb_photo_' + Date.now() + '.jpg';
      const path: string = ImageUtil.copyToCache(context, srcUri, fileName);
      if (this.photoPath.length > 0) {
        ImageUtil.removeIfExists(this.photoPath);
      }
      this.photoPath = path;
      this.previewUri = ImageUtil.toDisplayUri(path);
    } catch (err) {
      Toast.show('读取图片失败，请重新拍照或选择');
    }
  }

  /** 上传照片并切题，成功后进入切题结果页 */
  private async uploadAndSplit(): Promise<void> {
    if (this.photoPath.length === 0) {
      Toast.show('请先拍照或从相册选择图片');
      return;
    }
    if (this.grade.length === 0 || this.subject.length === 0) {
      Toast.show('请先选择年级和科目');
      return;
    }

    this.uploading = true;
    try {
      const file: FilePart = new FilePart(AppConfig.FIELD_FILE, this.photoPath, 'wrongbook.jpg', 'image/jpeg');
      const data: SplitData = await Api.splitPhoto(file, this.grade, this.subject);
      if (data.blocks.length === 0) {
        Toast.show('没有识别到题目，请换个角度重拍');
        return;
      }
      SessionStore.grade = this.grade;
      SessionStore.subject = this.subject;
      SessionStore.photoId = this.resolvePhotoId(data);
      SessionStore.blocks = data.blocks;
      router.pushUrl({ url: 'pages/SplitResult' });
    } catch (err) {
      const error = err as Error;
      Toast.show(error.message.length > 0 ? error.message : '切题失败，请重试');
    } finally {
      this.uploading = false;
    }
  }

  /** 切题接口返回的 data.photo 是拍照记录对象，从里面取 photoId */
  private resolvePhotoId(data: SplitData): number {
    const photo = data.photo;
    if (photo === undefined || photo.photoId === undefined) {
      return 0;
    }
    return Number(photo.photoId);
  }

  @Builder
  headerBar() {
    Column({ space: 3 }) {
      Text('拍照整理')
        .fontSize(18)
        .fontWeight(FontWeight.Bold)
        .fontColor(Theme.TEXT)
      Text('选择年级科目，上传后自动切题')
        .fontSize(12)
        .fontColor(Theme.TEXT_SUB)
    }
    .width('100%')
    .alignItems(HorizontalAlign.Start)
    .padding({ left: 16, right: 16, top: 10, bottom: 2 })
  }

  @Builder
  tagArea() {
    Column({ space: 6 }) {
      Text('年级')
        .fontSize(12)
        .fontColor(Theme.TEXT_SUB)
        .padding({ left: 16 })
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
        .padding({ left: 16 })
        .margin({ top: 6 })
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
    .margin({ top: 6 })
  }

  @Builder
  photoArea() {
    Stack() {
      if (this.previewUri.length > 0) {
        Image(this.previewUri)
          .width('100%')
          .height('100%')
          .objectFit(ImageFit.Cover)
      } else {
        Column({ space: 10 }) {
          Column() {
            Text('+')
              .fontSize(30)
              .fontColor(Theme.PRIMARY)
          }
          .width(58)
          .height(58)
          .borderRadius(29)
          .backgroundColor(Theme.PRIMARY_LIGHT)
          .justifyContent(FlexAlign.Center)

          Text('拍摄或选择一张试卷照片')
            .fontSize(14)
            .fontColor(Theme.TEXT)
          Text('自动识别题块，可一键去手写')
            .fontSize(12)
            .fontColor(Theme.TEXT_SUB)
        }
        .width('100%')
        .height('100%')
        .justifyContent(FlexAlign.Center)
      }
    }
    .width('100%')
    .layoutWeight(1)
    .margin({ left: 16, right: 16, top: 10, bottom: 10 })
    .backgroundColor(Theme.CARD)
    .borderRadius(Theme.RADIUS)
    .border({
      width: this.previewUri.length > 0 ? 0 : 1,
      color: '#D9DFEE',
      style: BorderStyle.Dashed
    })
    .clip(true)
  }

  @Builder
  actionBar() {
    Column({ space: 10 }) {
      Row({ space: 10 }) {
        Button('拍照')
          .layoutWeight(1)
          .height(44)
          .fontSize(15)
          .fontColor(Theme.TEXT)
          .backgroundColor(Theme.BG)
          .borderRadius(22)
          .onClick(() => {
            this.openCamera();
          })
        Button('从相册选择')
          .layoutWeight(1)
          .height(44)
          .fontSize(15)
          .fontColor(Theme.TEXT)
          .backgroundColor(Theme.BG)
          .borderRadius(22)
          .onClick(() => {
            this.openAlbum();
          })
      }
      .width('100%')

      Row({ space: 12 }) {
        Column({ space: 3 }) {
          Text(this.grade + ' · ' + (this.subject.length > 0 ? this.subject : '请选择科目'))
            .fontSize(12)
            .fontColor(Theme.TEXT)
          Text(this.previewUri.length > 0 ? '已选择 1 张照片' : '尚未选择照片')
            .fontSize(11)
            .fontColor(Theme.TEXT_WEAK)
        }
        .alignItems(HorizontalAlign.Start)
        .layoutWeight(1)

        Button('上传并切题')
          .height(44)
          .fontSize(15)
          .fontWeight(FontWeight.Medium)
          .fontColor(Color.White)
          .backgroundColor(Theme.PRIMARY)
          .borderRadius(22)
          .padding({ left: 22, right: 22 })
          .opacity(this.canUpload() ? 1 : 0.45)
          .enabled(this.canUpload())
          .onClick(() => {
            this.uploadAndSplit();
          })
      }
      .width('100%')
      .alignItems(VerticalAlign.Center)
    }
    .width('100%')
    .padding({ left: 16, right: 16, top: 12, bottom: 12 })
    .backgroundColor(Theme.CARD)
    .borderRadius({ topLeft: 20, topRight: 20 })
  }

  build() {
    Stack() {
      Column() {
        this.headerBar()
        this.tagArea()
        this.photoArea()
        this.actionBar()
      }
      .width('100%')
      .height('100%')
      .backgroundColor(Theme.BG)

      if (this.uploading) {
        Column() {
          Column({ space: 12 }) {
            LoadingProgress()
              .width(42)
              .height(42)
              .color(Theme.PRIMARY)
            Text('正在上传并切题…')
              .fontSize(14)
              .fontColor(Theme.TEXT)
            Text('试卷较大时可能需要十几秒')
              .fontSize(11)
              .fontColor(Theme.TEXT_SUB)
          }
          .padding({ left: 28, right: 28, top: 22, bottom: 22 })
          .backgroundColor(Theme.CARD)
          .borderRadius(Theme.RADIUS)
        }
        .width('100%')
        .height('100%')
        .backgroundColor('#66000000')
        .justifyContent(FlexAlign.Center)
      }
    }
    .width('100%')
    .height('100%')
  }
}
