package com.sciclife.wrongbook.controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.sciclife.common.annotation.Log;
import com.sciclife.common.core.controller.BaseController;
import com.sciclife.common.core.domain.AjaxResult;
import com.sciclife.common.core.page.TableDataInfo;
import com.sciclife.common.enums.BusinessType;
import com.sciclife.wrongbook.domain.WbPhoto;
import com.sciclife.wrongbook.domain.WbSplitResult;
import com.sciclife.wrongbook.service.IWbPhotoService;

/**
 * 错题拍照、切题与去手写
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/wrongbook/photo")
public class WbPhotoController extends BaseController
{
    @Autowired
    private IWbPhotoService wbPhotoService;

    /**
     * 上传试卷图片，调用百度OCR切题，返回题目图块与文本
     */
    @PreAuthorize("@ss.hasPermi('wb:photo:split')")
    @Log(title = "错题拍照切题", businessType = BusinessType.OTHER)
    @PostMapping("/split")
    public AjaxResult split(@RequestParam("file") MultipartFile file,
            @RequestParam(value = "grade", required = false) String grade,
            @RequestParam(value = "subject", required = false) String subject)
    {
        WbSplitResult result = wbPhotoService.split(file, grade, subject, getUsername(), getDeptId());
        return success(result);
    }

    /**
     * 试卷去手写，返回去手写后的图片路径
     */
    @PreAuthorize("@ss.hasPermi('wb:photo:deHandwriting')")
    @Log(title = "错题试卷去手写", businessType = BusinessType.OTHER)
    @PostMapping("/deHandwriting")
    public AjaxResult deHandwriting(@RequestParam(value = "file", required = false) MultipartFile file,
            @RequestParam(value = "imagePath", required = false) String imagePath)
    {
        String cleanImage = wbPhotoService.deHandwriting(file, imagePath);
        AjaxResult ajax = AjaxResult.success();
        ajax.put("imagePath", cleanImage);
        return ajax;
    }

    /**
     * 查询拍照切题记录列表
     */
    @PreAuthorize("@ss.hasPermi('wb:photo:list')")
    @GetMapping("/list")
    public TableDataInfo list(WbPhoto wbPhoto)
    {
        startPage();
        List<WbPhoto> list = wbPhotoService.selectWbPhotoList(wbPhoto);
        return getDataTable(list);
    }

    /**
     * 查询拍照切题记录详情（含OCR原始返回）
     */
    @PreAuthorize("@ss.hasPermi('wb:photo:query')")
    @GetMapping("/{photoId}")
    public AjaxResult getInfo(@PathVariable Long photoId)
    {
        return success(wbPhotoService.selectWbPhotoByPhotoId(photoId));
    }

    /**
     * 删除拍照切题记录
     */
    @PreAuthorize("@ss.hasPermi('wb:photo:remove')")
    @Log(title = "错题拍照记录", businessType = BusinessType.DELETE)
    @DeleteMapping("/{photoIds}")
    public AjaxResult remove(@PathVariable Long[] photoIds)
    {
        return toAjax(wbPhotoService.deleteWbPhotoByPhotoIds(photoIds));
    }
}
