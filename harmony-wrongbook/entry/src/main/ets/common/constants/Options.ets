/**
 * 年级、科目、题型、难度选项。
 * 年级/科目取值需与后端一致；科目按学段联动：小学 3 科、初中 6 科、高中 9 科。
 */
export const GRADE_OPTIONS: string[] = [
  '小学一年级', '小学二年级', '小学三年级', '小学四年级', '小学五年级', '小学六年级',
  '初中一年级', '初中二年级', '初中三年级',
  '高中一年级', '高中二年级', '高中三年级'
];

/** 学段标识 */
export const STAGE_PRIMARY: string = '小学';
export const STAGE_JUNIOR: string = '初中';
export const STAGE_SENIOR: string = '高中';

/** 小学科目 */
export const PRIMARY_SUBJECTS: string[] = ['语文', '数学', '英语'];
/** 初中科目 */
export const JUNIOR_SUBJECTS: string[] = ['语文', '数学', '英语', '物理', '化学', '政治'];
/** 高中科目 */
export const SENIOR_SUBJECTS: string[] = ['语文', '数学', '英语', '物理', '化学', '生物', '历史', '政治', '地理'];

/** 全部科目（用于字典值的合法性与筛选下拉） */
export const SUBJECT_OPTIONS: string[] = ['语文', '数学', '英语', '物理', '化学', '生物', '历史', '政治', '地理'];

/** 题型选项 */
export const QUESTION_TYPE_OPTIONS: string[] = [
  '单选题', '多选题', '填空题', '判断题', '解答题', '作文题', '其他'
];

/** 难度选项 */
export const DIFFICULTY_OPTIONS: string[] = [
  '简单', '中等', '困难'
];

/** 新增错题时的默认题型与难度 */
export const QUESTION_TYPE_DEFAULT: string = '其他';
export const DIFFICULTY_DEFAULT: string = '中等';

/** 列表筛选用的年级选项，首项表示不限 */
export const GRADE_FILTER_OPTIONS: string[] = ['全部'].concat(GRADE_OPTIONS);

/** 列表筛选用的科目选项，首项表示不限 */
export const SUBJECT_FILTER_OPTIONS: string[] = ['全部'].concat(SUBJECT_OPTIONS);

/** 学段与年级、科目的换算 */
export class StageUtil {
  /** 按年级前缀判断学段，未知年级返回空串 */
  static stageOfGrade(grade: string): string {
    if (grade.startsWith(STAGE_PRIMARY)) {
      return STAGE_PRIMARY;
    }
    if (grade.startsWith(STAGE_JUNIOR)) {
      return STAGE_JUNIOR;
    }
    if (grade.startsWith(STAGE_SENIOR)) {
      return STAGE_SENIOR;
    }
    return '';
  }

  /** 学段对应的科目兜底列表 */
  static subjectsOfStage(stage: string): string[] {
    if (stage === STAGE_PRIMARY) {
      return PRIMARY_SUBJECTS;
    }
    if (stage === STAGE_JUNIOR) {
      return JUNIOR_SUBJECTS;
    }
    if (stage === STAGE_SENIOR) {
      return SENIOR_SUBJECTS;
    }
    return SUBJECT_OPTIONS;
  }

  /** 年级对应的科目兜底列表 */
  static subjectsOfGrade(grade: string): string[] {
    return StageUtil.subjectsOfStage(StageUtil.stageOfGrade(grade));
  }

  /** 是否是合法的学段年级（字典校验用） */
  static isStageGrade(grade: string): boolean {
    return StageUtil.stageOfGrade(grade).length > 0;
  }
}
