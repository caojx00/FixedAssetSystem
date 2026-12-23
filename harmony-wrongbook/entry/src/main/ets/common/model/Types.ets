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
  /** 题块序号 */
  index: number;
  /** 识别出的题面文本 */
  text: string;
  /** 题块图地址，形如 /profile/xxx.jpg */
  imagePath: string;
  /** 题块在原图中的位置与尺寸 */
  left: number;
  top: number;
  width: number;
  height: number;
}

/** 拍照切题返回的数据体 */
export interface SplitData {
  /** 原图地址 */
  photo: string;
  /** 照片记录 id，部分实现会直接返回 photo 字段为 id */
  photoId?: number;
  /** 题块列表 */
  blocks: BlockItem[];
}

/** 拍照切题响应 */
export interface SplitResponse {
  code: number;
  msg: string;
  data?: SplitData;
}

/** 去手写请求体 */
export interface DeHandwritingBody {
  imagePath: string;
}

/** 去手写返回的数据体 */
export interface DeHandwritingData {
  imagePath: string;
}

/** 去手写响应 */
export interface DeHandwritingResponse {
  code: number;
  msg: string;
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
