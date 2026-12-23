/**
 * 年级、科目、题型、难度选项。
 * 取值必须与后端 WbConstants 中的白名单完全一致，否则保存/组卷会被后端校验拒绝。
 */
export const GRADE_OPTIONS: string[] = [
  '小学一年级', '小学二年级', '小学三年级', '小学四年级', '小学五年级', '小学六年级',
  '初中一年级', '初中二年级', '初中三年级',
  '高中一年级', '高中二年级', '高中三年级'
];

/** 科目选项 */
export const SUBJECT_OPTIONS: string[] = [
  '语文', '数学', '英语', '物理', '化学', '生物', '历史', '政治', '地理'
];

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
