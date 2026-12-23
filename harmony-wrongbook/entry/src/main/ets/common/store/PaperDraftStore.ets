import { QuestionItem } from '../model/Types';

/**
 * 组卷草稿：错题本里勾选的题目与当前筛选条件，
 * 在「错题本 -> 组卷」之间传递，避免用 url 参数传大对象。
 */
export class PaperDraftStore {
  static questions: QuestionItem[] = [];
  static grade: string = '';
  static subject: string = '';

  static reset(): void {
    PaperDraftStore.questions = [];
  }

  static isEmpty(): boolean {
    return PaperDraftStore.questions.length === 0;
  }
}
