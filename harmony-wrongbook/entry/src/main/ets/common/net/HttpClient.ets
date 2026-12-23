import { http } from '@kit.NetworkKit';
import { BusinessError } from '@kit.BasicServicesKit';
import { AppConfig } from '../constants/AppConfig';
import { UserStore } from '../store/UserStore';

/** 统一的业务/网络异常，message 可直接展示给用户 */
export class ApiError extends Error {
  code: number = -1;

  constructor(code: number, message: string) {
    super(message);
    this.name = 'ApiError';
    this.code = code;
  }
}

/** multipart 表单中的普通文本字段 */
export class FormField {
  name: string;
  value: string;

  constructor(name: string, value: string) {
    this.name = name;
    this.value = value;
  }
}

/** multipart 表单中的文件字段，filePath 必须是应用沙箱路径 */
export class FilePart {
  fieldName: string;
  filePath: string;
  fileName: string;
  contentType: string;

  constructor(fieldName: string, filePath: string, fileName: string, contentType: string) {
    this.fieldName = fieldName;
    this.filePath = filePath;
    this.fileName = fileName;
    this.contentType = contentType;
  }
}

/**
 * 网络层统一封装：
 * - 自动拼接 AppConfig.BASE_URL
 * - 自动注入 Authorization: Bearer <token>
 * - 统一处理 HTTP 状态码、401 过期清理、超时等异常，抛出 ApiError
 */
export class HttpClient {
  /** 提交 JSON 请求体 */
  static async postJson(path: string, body: Object): Promise<string> {
    const options: http.HttpRequestOptions = {
      method: http.RequestMethod.POST,
      header: HttpClient.jsonHeader(),
      extraData: JSON.stringify(body),
      expectDataType: http.HttpDataType.STRING,
      connectTimeout: AppConfig.CONNECT_TIMEOUT,
      readTimeout: AppConfig.READ_TIMEOUT
    };
    return HttpClient.send(AppConfig.BASE_URL + path, options);
  }

  /** 提交 application/x-www-form-urlencoded 表单（后端用 @RequestParam 接收时使用） */
  static async postForm(path: string, body: string): Promise<string> {
    const header: Record<string, string> = HttpClient.authHeader();
    header['Content-Type'] = 'application/x-www-form-urlencoded';
    const options: http.HttpRequestOptions = {
      method: http.RequestMethod.POST,
      header: header,
      extraData: body,
      expectDataType: http.HttpDataType.STRING,
      connectTimeout: AppConfig.CONNECT_TIMEOUT,
      readTimeout: AppConfig.UPLOAD_TIMEOUT
    };
    return HttpClient.send(AppConfig.BASE_URL + path, options);
  }

  /** GET 请求，path 里可自带查询串 */
  static async getJson(path: string): Promise<string> {
    const options: http.HttpRequestOptions = {
      method: http.RequestMethod.GET,
      header: HttpClient.jsonHeader(),
      expectDataType: http.HttpDataType.STRING,
      connectTimeout: AppConfig.CONNECT_TIMEOUT,
      readTimeout: AppConfig.READ_TIMEOUT
    };
    return HttpClient.send(AppConfig.BASE_URL + path, options);
  }

  /** PUT 请求 */
  static async putJson(path: string, body: Object): Promise<string> {
    const options: http.HttpRequestOptions = {
      method: http.RequestMethod.PUT,
      header: HttpClient.jsonHeader(),
      extraData: JSON.stringify(body),
      expectDataType: http.HttpDataType.STRING,
      connectTimeout: AppConfig.CONNECT_TIMEOUT,
      readTimeout: AppConfig.READ_TIMEOUT
    };
    return HttpClient.send(AppConfig.BASE_URL + path, options);
  }

  /** DELETE 请求 */
  static async deleteJson(path: string): Promise<string> {
    const options: http.HttpRequestOptions = {
      method: http.RequestMethod.DELETE,
      header: HttpClient.jsonHeader(),
      expectDataType: http.HttpDataType.STRING,
      connectTimeout: AppConfig.CONNECT_TIMEOUT,
      readTimeout: AppConfig.READ_TIMEOUT
    };
    return HttpClient.send(AppConfig.BASE_URL + path, options);
  }

  /**
   * 下载二进制内容（PDF / Word 等），返回 ArrayBuffer。
   * 该接口同样会带上 Authorization 头，下载失败时抛 ApiError。
   */
  static async download(path: string): Promise<ArrayBuffer> {
    const request = http.createHttp();
    try {
      const options: http.HttpRequestOptions = {
        method: http.RequestMethod.GET,
        header: HttpClient.authHeader(),
        expectDataType: http.HttpDataType.ARRAY_BUFFER,
        usingCache: false,
        connectTimeout: AppConfig.CONNECT_TIMEOUT,
        readTimeout: AppConfig.UPLOAD_TIMEOUT
      };
      const response = await request.request(AppConfig.BASE_URL + path, options);
      const status: number = response.responseCode as number;
      if (status === 401) {
        await UserStore.clearToken();
        throw new ApiError(401, '登录已过期，请重新登录');
      }
      if (status < 200 || status >= 300) {
        throw new ApiError(status, '下载失败（HTTP ' + status + '）');
      }
      const buffer: ArrayBuffer = response.result as ArrayBuffer;
      if (buffer.byteLength === 0) {
        throw new ApiError(-1, '下载失败：文件内容为空');
      }
      return buffer;
    } catch (err) {
      if (err instanceof ApiError) {
        throw err;
      }
      const error = err as BusinessError;
      throw new ApiError(-1, HttpClient.describe(error));
    } finally {
      request.destroy();
    }
  }

  /** 提交 multipart 表单（文本字段 + 单个文件），用于拍照切题 */
  static async postMultipart(path: string, fields: FormField[], file: FilePart): Promise<string> {
    const header: Record<string, string> = HttpClient.authHeader();
    // multiFormDataList 仅在 Content-Type 为 multipart/form-data 时生效，boundary 由系统补全
    header['Content-Type'] = 'multipart/form-data';

    const parts: http.MultiFormData[] = [];
    fields.forEach((field: FormField) => {
      parts.push({
        name: field.name,
        contentType: 'text/plain',
        data: field.value
      });
    });
    parts.push({
      name: file.fieldName,
      contentType: file.contentType,
      filePath: file.filePath,
      remoteFileName: file.fileName
    });

    const options: http.HttpRequestOptions = {
      method: http.RequestMethod.POST,
      header: header,
      multiFormDataList: parts,
      expectDataType: http.HttpDataType.STRING,
      connectTimeout: AppConfig.CONNECT_TIMEOUT,
      readTimeout: AppConfig.UPLOAD_TIMEOUT
    };
    return HttpClient.send(AppConfig.BASE_URL + path, options);
  }

  private static jsonHeader(): Record<string, string> {
    const header: Record<string, string> = HttpClient.authHeader();
    header['Content-Type'] = 'application/json;charset=utf-8';
    return header;
  }

  private static authHeader(): Record<string, string> {
    const header: Record<string, string> = {};
    const token: string = UserStore.getToken();
    if (token.length > 0) {
      header['Authorization'] = 'Bearer ' + token;
    }
    return header;
  }

  private static async send(url: string, options: http.HttpRequestOptions): Promise<string> {
    const request = http.createHttp();
    try {
      const response = await request.request(url, options);
      const status: number = response.responseCode as number;
      const body: string = response.result as string;

      if (status === 401) {
        await UserStore.clearToken();
        throw new ApiError(401, '登录已过期，请重新登录');
      }
      if (status < 200 || status >= 300) {
        throw new ApiError(status, '请求失败（HTTP ' + status + '）');
      }
      if (body.length === 0) {
        throw new ApiError(-1, '服务端返回内容为空');
      }
      return body;
    } catch (err) {
      if (err instanceof ApiError) {
        throw err;
      }
      const error = err as BusinessError;
      throw new ApiError(-1, HttpClient.describe(error));
    } finally {
      request.destroy();
    }
  }

  /** 把 HarmonyOS 网络错误码翻译成用户能看懂的提示 */
  private static describe(error: BusinessError): string {
    const code: number = error.code;
    if (code === 2300006) {
      return '解析服务器地址失败，请检查后端地址配置';
    }
    if (code === 2300007) {
      return '无法连接服务器，请检查网络与后端地址';
    }
    if (code === 2300028) {
      return '请求超时，请稍后重试';
    }
    if (code === 201) {
      return '没有网络访问权限';
    }
    return '网络异常（' + code + '），请稍后重试';
  }
}
