import { fileIo as fs } from '@kit.CoreFileKit';
import { common } from '@kit.AbilityKit';

/** 应用缓存目录下的文件读写，用于保存下载的 PDF / Word */
export class FileUtil {
  /** 拼接缓存目录下的文件绝对路径 */
  static buildCachePath(context: common.UIAbilityContext, fileName: string): string {
    return context.cacheDir + '/' + fileName;
  }

  /** 把二进制内容写入文件，存在同名文件时覆盖 */
  static saveArrayBuffer(filePath: string, data: ArrayBuffer): void {
    const file = fs.openSync(filePath, fs.OpenMode.READ_WRITE | fs.OpenMode.CREATE | fs.OpenMode.TRUNC);
    try {
      fs.writeSync(file.fd, data);
    } finally {
      fs.closeSync(file);
    }
  }

  /** 文件是否存在 */
  static exists(filePath: string): boolean {
    try {
      return fs.accessSync(filePath);
    } catch (err) {
      return false;
    }
  }
}
