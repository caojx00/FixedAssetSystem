import { Theme } from '../common/constants/Theme';

/**
 * 横向滑动标签选择器：用于年级、科目。
 * 选中项高亮，回调由父组件处理。
 */
@Component
export struct TagSelector {
  @Prop options: string[] = [];
  @Prop selected: string = '';
  onSelect: (value: string) => void = () => {
  };

  build() {
    Scroll() {
      Row({ space: 8 }) {
        ForEach(this.options, (item: string) => {
          Text(item)
            .fontSize(13)
            .fontColor(this.selected === item ? Color.White : Theme.TEXT_SUB)
            .backgroundColor(this.selected === item ? Theme.PRIMARY : Theme.CARD)
            .border({
              width: 1,
              color: this.selected === item ? Theme.PRIMARY : Theme.LINE
            })
            .borderRadius(16)
            .padding({ left: 14, right: 14, top: 7, bottom: 7 })
            .onClick(() => {
              this.onSelect(item);
            })
        }, (item: string) => item)
      }
      .padding({ left: 16, right: 16 })
    }
    .scrollable(ScrollDirection.Horizontal)
    .scrollBar(BarState.Off)
    .width('100%')
  }
}
