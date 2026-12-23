import { ApiError, FilePart, FormField, HttpClient } from './HttpClient';
import { AppConfig } from '../constants/AppConfig';
import {
  CommonResponse,
  DeHandwritingBody,
  DeHandwritingResponse,
  LoginBody,
  LoginResponse,
  QuestionSaveBody,
  SplitData,
  SplitResponse
} from '../model/Types';

/**
 * 错题管理相关接口，路径与后端 fas-fixManage 约定一致：
 * POST /login                          登录，返回 token
 * POST /wrongbook/photo/split          上传照片切题（multipart: file / grade / subject）
 * POST /wrongbook/photo/deHandwriting  去手写（imagePath）
 * POST /wrongbook/question             保存错题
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

  /** 去手写，返回处理后的图片路径 */
  static async deHandwriting(imagePath: string): Promise<string> {
    const body: DeHandwritingBody = { imagePath: imagePath };
    const text: string = await HttpClient.postJson('/wrongbook/photo/deHandwriting', body);
    const res = JSON.parse(text) as DeHandwritingResponse;
    Api.ensureOk(res.code, res.msg);
    if (res.data === undefined || res.data.imagePath.length === 0) {
      throw new ApiError(-1, '去手写失败：未返回图片');
    }
    return res.data.imagePath;
  }

  /** 保存一道错题 */
  static async saveQuestion(body: QuestionSaveBody): Promise<void> {
    const text: string = await HttpClient.postJson('/wrongbook/question', body);
    const res = JSON.parse(text) as CommonResponse;
    Api.ensureOk(res.code, res.msg);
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
