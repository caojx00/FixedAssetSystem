/** 年级选项（与后端 grade 字段的取值保持一致） */
export const GRADE_OPTIONS: string[] = [
  '一年级', '二年级', '三年级', '四年级', '五年级', '六年级',
  '七年级', '八年级', '九年级',
  '高一', '高二', '高三'
];

/** 科目选项（与后端 subject 字段的取值保持一致） */
export const SUBJECT_OPTIONS: string[] = [
  '语文', '数学', '英语', '物理', '化学', '生物', '政治', '历史', '地理'
];

/** 题型选项，第一项为默认值 */
export const QUESTION_TYPE_OPTIONS: string[] = [
  '未分类', '选择题', '填空题', '解答题', '判断题'
];

/** 难度选项，第一项为默认值 */
export const DIFFICULTY_OPTIONS: string[] = [
  '未标注', '简单', '中等', '困难'
];
