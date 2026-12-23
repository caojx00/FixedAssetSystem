import { photoAccessHelper } from '@kit.MediaLibraryKit';
import { camera, cameraPicker } from '@kit.CameraKit';
import { fileIo as fs } from '@kit.CoreFileKit';
import { common } from '@kit.AbilityKit';

/** 取图结果：uri 为空且 cancel 为 true 表示用户取消 */
export class PickResult {
  uri: string = '';
  cancel: boolean = true;
}

/**
 * 图片获取与本地文件处理。
 * 相机/相册都走系统 Picker，不需要申请相机与相册权限；
 * Picker 返回的是媒体库 uri，上传前必须复制到应用缓存目录（request/http 只能读沙箱路径）。
 */
export class ImageUtil {
  /** 打开系统相册选择一张图片 */
  static async pickFromAlbum(): Promise<PickResult> {
    const options = new photoAccessHelper.PhotoSelectOptions();
    options.MIMEType = photoAccessHelper.PhotoViewMIMETypes.IMAGE_TYPE;
    options.maxSelectNumber = 1;

    const picker = new photoAccessHelper.PhotoViewPicker();
    const result = await picker.select(options);

    const pick = new PickResult();
    if (result.photoUris.length > 0) {
      pick.uri = result.photoUris[0];
      pick.cancel = false;
    }
    return pick;
  }

  /** 拉起系统相机拍照（CameraPicker，无需相机权限） */
  static async takePhoto(context: common.UIAbilityContext): Promise<PickResult> {
    const profile: cameraPicker.PickerProfile = {
      cameraPosition: camera.CameraPosition.CAMERA_POSITION_BACK
    };
    const result = await cameraPicker.pick(context, [cameraPicker.PickerMediaType.PHOTO], profile);

    const pick = new PickResult();
    // resultCode 为 0 表示拍照成功，-1 表示取消或失败
    if (result.resultCode === 0 && result.resultUri.length > 0) {
      pick.uri = result.resultUri;
      pick.cancel = false;
    }
    return pick;
  }

  /**
   * 把 Picker 返回的 uri 复制到应用缓存目录，返回沙箱绝对路径。
   * 用 fd 复制，避免直接按路径读取媒体库文件失败。
   */
  static copyToCache(context: common.UIAbilityContext, srcUri: string, fileName: string): string {
    const destPath: string = context.cacheDir + '/' + fileName;
    const srcFile = fs.openSync(srcUri, fs.OpenMode.READ_ONLY);
    try {
      fs.copyFileSync(srcFile.fd, destPath);
    } finally {
      fs.closeSync(srcFile);
    }
    return destPath;
  }

  /** 沙箱路径转成 Image 组件可加载的 file:// 地址 */
  static toDisplayUri(sandboxPath: string): string {
    return 'file://' + sandboxPath;
  }

  /** 删除缓存文件，文件不存在时静默忽略 */
  static removeIfExists(sandboxPath: string): void {
    if (sandboxPath.length === 0) {
      return;
    }
    try {
      if (fs.accessSync(sandboxPath)) {
        fs.unlinkSync(sandboxPath);
      }
    } catch (err) {
      // 清理失败不影响业务流程
    }
  }
}
