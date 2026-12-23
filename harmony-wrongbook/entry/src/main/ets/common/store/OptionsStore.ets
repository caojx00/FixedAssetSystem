import { GRADE_OPTIONS, SUBJECT_OPTIONS, StageUtil } from '../constants/Options';
import { Api } from '../net/Api';

/**
 * 年级/科目选项来源：优先用后端字典（dictLabel），拉不到时退回本地兜底列表。
 * 兜底列表与字典保持同一套取值；科目始终按学段联动。
 */
export class OptionsStore {
  private static grades: string[] = GRADE_OPTIONS;
  private static subjects: string[] = SUBJECT_OPTIONS;
  private static loadTask: Promise<void> | null = null;

  /** 只加载一次，失败不抛异常，静默使用兜底列表 */
  static ensureLoaded(): Promise<void> {
    const running: Promise<void> | null = OptionsStore.loadTask;
    if (running !== null) {
      return running;
    }
    const created: Promise<void> = OptionsStore.doLoad();
    OptionsStore.loadTask = created;
    return created;
  }

  private static async doLoad(): Promise<void> {
    try {
      const grades: string[] = await Api.dictOptions('wb_grade');
      if (OptionsStore.validGrades(grades)) {
        OptionsStore.grades = grades;
      }
    } catch (err) {
      // 字典接口不可用，保留本地年级列表
    }
    try {
      const subjects: string[] = await Api.dictOptions('wb_subject');
      const known: string[] = [];
      for (let i = 0; i < subjects.length; i++) {
        if (SUBJECT_OPTIONS.indexOf(subjects[i]) >= 0) {
          known.push(subjects[i]);
        }
      }
      if (known.length > 0) {
        OptionsStore.subjects = known;
      }
    } catch (err) {
      // 字典接口不可用，保留本地科目列表
    }
  }

  /** 年级字典必须都能按前缀识别学段，否则视为不可用 */
  private static validGrades(list: string[]): boolean {
    if (list.length === 0) {
      return false;
    }
    for (let i = 0; i < list.length; i++) {
      if (!StageUtil.isStageGrade(list[i])) {
        return false;
      }
    }
    return true;
  }

  static gradeOptions(): string[] {
    return OptionsStore.grades;
  }

  /** 年级 -> 学段 -> 该学段科目；字典里没有的科目会被过滤掉 */
  static subjectsOfGrade(grade: string): string[] {
    const stageSubjects: string[] = StageUtil.subjectsOfGrade(grade);
    const options: string[] = [];
    for (let i = 0; i < stageSubjects.length; i++) {
      if (OptionsStore.subjects.indexOf(stageSubjects[i]) >= 0) {
        options.push(stageSubjects[i]);
      }
    }
    return options.length > 0 ? options : stageSubjects;
  }

  /** 学段默认科目（用于初始值） */
  static defaultSubject(grade: string): string {
    const subjects: string[] = OptionsStore.subjectsOfGrade(grade);
    return subjects.length > 1 ? subjects[1] : '';
  }
}
