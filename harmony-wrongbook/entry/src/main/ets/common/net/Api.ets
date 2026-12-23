import { ApiError, FilePart, FormField, HttpClient } from './HttpClient';
import { AppConfig } from '../constants/AppConfig';
import {
  CommonResponse,
  DeHandwritingResponse,
  DictItem,
  DictResponse,
  LoginBody,
  LoginResponse,
  PaperGenerateBody,
  PaperGenerateResponse,
  PaperInfo,
  PaperListResponse,
  PaperDetailResponse,
  QuestionDetailResponse,
  QuestionItem,
  QuestionListResponse,
  QuestionSaveBody,
  QuestionUpdateBody,
  SplitData,
  SplitResponse
} from '../model/Types';

/**
 * 错题管理与组卷相关接口。
 *
 * POST   /login                          登录
 * GET    /wrongbook/question/list        错题分页列表
 * GET    /wrongbook/question/{id}        错题详情
 * POST   /wrongbook/question             新增错题
 * PUT    /wrongbook/question             修改错题
 * DELETE /wrongbook/question/{ids}       删除错题
 * POST   /wrongbook/photo/split          拍照切题
 * POST   /wrongbook/photo/deHandwriting  去手写
 * POST   /wrongbook/paper/generate       组卷
 * GET    /wrongbook/paper/list           试卷分页列表
 * GET    /wrongbook/paper/{id}           试卷详情
 * GET    /wrongbook/paper/download/{id}  下载 PDF / Word
 * DELETE /wrongbook/paper/{ids}          删除试卷
 */
export class Api {
  /** 登录，成功返回 token */
  static async login(username: string, password: string): Promise<string> {
    const body: LoginBody = { username: username, password: password };
    const text: string = await HttpClient.postJson('/login', body);
    const res = JSON.parse(text) as LoginResponse;
    Api.ensureOk(res.code, res.msg);
    const token: string = res.token === undefined ? '' : res.token;
    if (token.length === 0) {
      throw new ApiError(-1, '登录成功但未返回 token');
    }
    return token;
  }

  /** 上传照片并按题切块 */
  static async splitPhoto(file: FilePart, grade: string, subject: string): Promise<SplitData> {
    const fields: FormField[] = [
      new FormField('grade', grade),
      new FormField('subject', subject)
    ];
    const text: string = await HttpClient.postMultipart('/wrongbook/photo/split', fields, file);
    const res = JSON.parse(text) as SplitResponse;
    Api.ensureOk(res.code, res.msg);
    if (res.data === undefined) {
      throw new ApiError(-1, '切题失败：未返回数据');
    }
    return res.data;
  }

  /** 去手写，返回处理后的图片路径（后端按表单参数接收 imagePath，路径放在响应顶层） */
  static async deHandwriting(imagePath: string): Promise<string> {
    const form: string = 'imagePath=' + encodeURIComponent(imagePath);
    const text: string = await HttpClient.postForm('/wrongbook/photo/deHandwriting', form);
    const res = JSON.parse(text) as DeHandwritingResponse;
    Api.ensureOk(res.code, res.msg);
    const direct: string = res.imagePath === undefined ? '' : res.imagePath;
    if (direct.length > 0) {
      return direct;
    }
    if (res.data !== undefined && res.data.imagePath.length > 0) {
      return res.data.imagePath;
    }
    throw new ApiError(-1, '去手写失败：未返回图片');
  }

  /** 保存一道错题 */
  static async saveQuestion(body: QuestionSaveBody): Promise<void> {
    const text: string = await HttpClient.postJson('/wrongbook/question', body);
    const res = JSON.parse(text) as CommonResponse;
    Api.ensureOk(res.code, res.msg);
  }

  /** 错题分页列表，条件为空时传空串表示不过滤 */
  static async listQuestions(pageNum: number, pageSize: number, grade: string,
    subject: string, keyword: string): Promise<QuestionListResponse> {
    const path: string = '/wrongbook/question/list?pageNum=' + pageNum +
      '&pageSize=' + pageSize +
      '&grade=' + encodeURIComponent(grade) +
      '&subject=' + encodeURIComponent(subject) +
      '&keyword=' + encodeURIComponent(keyword);
    const text: string = await HttpClient.getJson(path);
    const res = JSON.parse(text) as QuestionListResponse;
    Api.ensureOk(res.code, res.msg);
    return res;
  }

  /** 错题详情 */
  static async getQuestion(id: number): Promise<QuestionItem> {
    const text: string = await HttpClient.getJson('/wrongbook/question/' + id);
    const res = JSON.parse(text) as QuestionDetailResponse;
    Api.ensureOk(res.code, res.msg);
    if (res.data === undefined) {
      throw new ApiError(-1, '题目不存在或已被删除');
    }
    return res.data;
  }

  /** 修改错题 */
  static async updateQuestion(body: QuestionUpdateBody): Promise<void> {
    const text: string = await HttpClient.putJson('/wrongbook/question', body);
    const res = JSON.parse(text) as CommonResponse;
    Api.ensureOk(res.code, res.msg);
  }

  /** 删除错题，ids 支持逗号分隔的多个 id */
  static async deleteQuestions(ids: string): Promise<void> {
    const text: string = await HttpClient.deleteJson('/wrongbook/question/' + ids);
    const res = JSON.parse(text) as CommonResponse;
    Api.ensureOk(res.code, res.msg);
  }

  /** 组卷，成功时尽量返回后端生成的试卷信息 */
  static async generatePaper(body: PaperGenerateBody): Promise<PaperInfo | null> {
    const text: string = await HttpClient.postJson('/wrongbook/paper/generate', body);
    const res = JSON.parse(text) as PaperGenerateResponse;
    Api.ensureOk(res.code, res.msg);
    return res.data === undefined ? null : res.data;
  }

  /** 试卷分页列表 */
  static async listPapers(pageNum: number, pageSize: number, title: string): Promise<PaperListResponse> {
    const path: string = '/wrongbook/paper/list?pageNum=' + pageNum +
      '&pageSize=' + pageSize +
      '&title=' + encodeURIComponent(title);
    const text: string = await HttpClient.getJson(path);
    const res = JSON.parse(text) as PaperListResponse;
    Api.ensureOk(res.code, res.msg);
    return res;
  }

  /** 试卷详情 */
  static async getPaper(id: number): Promise<PaperInfo> {
    const text: string = await HttpClient.getJson('/wrongbook/paper/' + id);
    const res = JSON.parse(text) as PaperDetailResponse;
    Api.ensureOk(res.code, res.msg);
    if (res.data === undefined) {
      throw new ApiError(-1, '试卷不存在或已被删除');
    }
    return res.data;
  }

  /** 删除试卷 */
  static async deletePapers(ids: string): Promise<void> {
    const text: string = await HttpClient.deleteJson('/wrongbook/paper/' + ids);
    const res = JSON.parse(text) as CommonResponse;
    Api.ensureOk(res.code, res.msg);
  }

  /** 下载试卷文件（pdf / word），返回二进制内容，需要调用方自行落盘 */
  static async downloadPaper(id: number, format: string): Promise<ArrayBuffer> {
    return HttpClient.download('/wrongbook/paper/download/' + id + '?format=' + format);
  }

  /**
   * 字典选项：GET /system/dict/data/type/{dictType}
   * 返回中文字典标签（dictLabel 优先，缺失时退回 dictValue），失败由调用方兜底。
   */
  static async dictOptions(dictType: string): Promise<string[]> {
    const path: string = '/system/dict/data/type/' + encodeURIComponent(dictType);
    const text: string = await HttpClient.getJson(path);
    const res = JSON.parse(text) as DictResponse;
    Api.ensureOk(res.code, res.msg);
    const items: DictItem[] = res.data === undefined ? [] : res.data;
    const options: string[] = [];
    for (let i = 0; i < items.length; i++) {
      const label: string = items[i].dictLabel === undefined ? '' : items[i].dictLabel;
      const value: string = items[i].dictValue === undefined ? '' : items[i].dictValue;
      const option: string = label.length > 0 ? label : value;
      if (option.length > 0 && options.indexOf(option) < 0) {
        options.push(option);
      }
    }
    return options;
  }

  /** RuoYi 约定 code === 200 为成功，其余按失败处理 */
  private static ensureOk(code: number, msg?: string): void {
    if (code === 200) {
      return;
    }
    const message: string = msg === undefined ? '' : msg;
    throw new ApiError(code, message.length > 0 ? message : '请求失败');
  }
}
