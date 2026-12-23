/**
 * 接口出入参类型。
 * 字段名与后端 DTO 严格对齐：错题主键是 questionId，试卷主键是 paperId，
 * includeAnswer 用字符串 "1"/"0"，组卷题目顺序字段是 sortNo。
 */

/** 登录请求体，对应 RuoYi POST /login 的 JsonBody */
export interface LoginBody {
  username: string;
  password: string;
}

/** 登录响应，RuoYi 的 token 直接在顶层 */
export interface LoginResponse {
  code: number;
  msg: string;
  token?: string;
}

/** 切题返回的题块 */
export interface BlockItem {
  /** 题目序号（从 1 开始） */
  index: number;
  /** 识别文本 */
  text: string;
  /** 切图访问路径，形如 /profile/xxx.png */
  imagePath: string;
  /** 在原图中的位置与尺寸 */
  left: number;
  top: number;
  width: number;
  height: number;
}

/** 拍照记录（切题接口的 data.photo 是对象，不是路径字符串） */
export interface PhotoInfo {
  photoId?: number;
  /** 原图访问路径 */
  imagePath?: string;
  imageName?: string;
  grade?: string;
  subject?: string;
  blockCount?: number;
  status?: string;
}

/** 拍照切题返回的数据体 */
export interface SplitData {
  photo?: PhotoInfo;
  blocks: BlockItem[];
}

/** 拍照切题响应 */
export interface SplitResponse {
  code: number;
  msg: string;
  data?: SplitData;
}

/** 去手写请求参数，后端按表单参数接收 */
/** 去手写返回的数据体（兼容 data 包装） */
export interface DeHandwritingData {
  imagePath: string;
}

/** 去手写响应：后端把 imagePath 直接放在顶层 */
export interface DeHandwritingResponse {
  code: number;
  msg: string;
  imagePath?: string;
  data?: DeHandwritingData;
}

/** 保存错题的请求体 */
export interface QuestionSaveBody {
  grade: string;
  subject: string;
  content: string;
  answer: string;
  analysis: string;
  questionType: string;
  difficulty: string;
  /** 带笔迹的原图 */
  originalImage: string;
  /** 去手写后的图，未去手写时传空串 */
  cleanImage: string;
  /** 所属照片 id */
  photoId: number;
}

/** 只有 code / msg 的通用响应 */
export interface CommonResponse {
  code: number;
  msg: string;
}

/** 错题实体（列表与详情共用，字段对齐 WbQuestion） */
export interface QuestionItem {
  questionId: number;
  photoId?: number;
  grade: string;
  subject: string;
  questionType: string;
  difficulty: string;
  content: string;
  answer: string;
  analysis: string;
  /** 带笔迹原图，相对路径 */
  originalImage?: string;
  /** 去手写图，未处理时为空 */
  cleanImage?: string;
  /** 0 未掌握 1 复习中 2 已掌握 */
  status?: string;
  createTime?: string;
}

/** 错题分页响应，rows/total 沿用 RuoYi TableDataInfo */
export interface QuestionListResponse {
  code: number;
  msg: string;
  rows?: QuestionItem[];
  total?: number;
}

/** 错题详情响应 */
export interface QuestionDetailResponse {
  code: number;
  msg: string;
  data?: QuestionItem;
}

/** 编辑错题的请求体（PUT 全量提交，主键用 questionId） */
export interface QuestionUpdateBody {
  questionId: number;
  grade: string;
  subject: string;
  content: string;
  answer: string;
  analysis: string;
  questionType: string;
  difficulty: string;
  originalImage: string;
  cleanImage: string;
  photoId: number;
}

/** 试卷里的一道题（对应 WbPaperQuestion，题目详情在 question 字段里） */
export interface PaperQuestionItem {
  id?: number;
  paperId?: number;
  questionId: number;
  /** 题目顺序，从 1 开始 */
  sortNo?: number;
  score: number;
  question?: QuestionItem;
}

/** 试卷信息（对应 WbPaper） */
export interface PaperInfo {
  paperId: number;
  title: string;
  grade: string;
  subject: string;
  /** "1" 附答案，"0" 不附答案 */
  includeAnswer?: string;
  questionCount?: number;
  totalScore?: number;
  pdfPath?: string;
  wordPath?: string;
  remark?: string;
  createTime?: string;
  questions?: PaperQuestionItem[];
}

/** 试卷分页响应 */
export interface PaperListResponse {
  code: number;
  msg: string;
  rows?: PaperInfo[];
  total?: number;
}

/** 试卷详情响应 */
export interface PaperDetailResponse {
  code: number;
  msg: string;
  data?: PaperInfo;
}

/** 组卷时提交的单题（对应 WbPaperItem） */
export interface PaperQuestionInput {
  questionId: number;
  sortNo: number;
  score: number;
  /** 本题题间空白，整数毫米：0 / 10 / 20 / 30；跟随全局时不传该字段 */
  gap?: number;
}

/** 组卷请求体（对应 WbPaperGenerateRequest） */
export interface PaperGenerateBody {
  title: string;
  grade: string;
  subject: string;
  /** "1" 附答案，"0" 不附答案 */
  includeAnswer: string;
  /** 题间空白，单位毫米：0 / 10 / 20 / 30 */
  questionGap: number;
  questions: PaperQuestionInput[];
}

/** 组卷响应 */
export interface PaperGenerateResponse {
  code: number;
  msg: string;
  data?: PaperInfo;
}

/** 页面间通过路由参数传递的 id */
export interface IdParams {
  id?: number;
}

/** 字典项，对应 RuoYi SysDictData 的常用字段 */
export interface DictItem {
  dictLabel?: string;
  dictValue?: string;
  dictType?: string;
}

/** 字典数据响应 */
export interface DictResponse {
  code: number;
  msg: string;
  data?: DictItem[];
}
