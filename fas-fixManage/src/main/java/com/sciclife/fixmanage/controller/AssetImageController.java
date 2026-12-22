package com.sciclife.fixmanage.controller;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.sciclife.common.annotation.Log;
import com.sciclife.common.core.controller.BaseController;
import com.sciclife.common.core.domain.AjaxResult;
import com.sciclife.common.enums.BusinessType;
import com.sciclife.fixmanage.audit.AssetAuditLog;
import com.sciclife.fixmanage.domain.AssetImage;
import com.sciclife.fixmanage.service.IAssetImageService;

/**
 * 固定资产图片操作处理
 * 
 * @author ruoyi
 */
@RestController
@RequestMapping("/fixmanage/asset/image")
public class AssetImageController extends BaseController
{
    @Autowired
    private IAssetImageService assetImageService;

    /**
     * 获取指定资产的图片列表（按排序序号升序）
     */
    @PreAuthorize("@ss.hasPermi('fixmanage:asset:query')")
    @GetMapping("/list/{assetId}")
    public AjaxResult list(@PathVariable Long assetId)
    {
        return success(assetImageService.selectAssetImageListByAssetId(assetId));
    }

    /**
     * 批量新增图片（支持单张，追加到该资产图片末尾）
     */
    @PreAuthorize("@ss.hasPermi('fixmanage:asset:edit')")
    @Log(title = "固定资产图片", businessType = BusinessType.INSERT)
    @PostMapping("/{assetId}")
    public AjaxResult add(@PathVariable Long assetId, @RequestBody List<AssetImage> images)
    {
        int rows = assetImageService.insertAssetImages(assetId, images, getUsername());
        AssetAuditLog.success("新增图片", "assetId=" + assetId, "新增图片数=" + rows);
        return toAjax(rows);
    }

    /**
     * 调整指定资产下的图片排序（imageId 必须属于路径中的资产，否则整单拒绝）
     */
    @PreAuthorize("@ss.hasPermi('fixmanage:asset:edit')")
    @Log(title = "固定资产图片", businessType = BusinessType.UPDATE)
    @PutMapping("/sort/{assetId}")
    public AjaxResult sort(@PathVariable Long assetId, @RequestBody List<AssetImage> images)
    {
        int rows = assetImageService.updateAssetImageSort(assetId, images, getUsername());
        List<Long> imageIds = new ArrayList<Long>();
        for (AssetImage image : images)
        {
            if (image != null && image.getImageId() != null)
            {
                imageIds.add(image.getImageId());
            }
        }
        AssetAuditLog.success("图片排序", "assetId=" + assetId + ", imageIds=" + imageIds, "影响图片数=" + rows);
        return toAjax(rows);
    }

    /**
     * 批量删除图片
     */
    @PreAuthorize("@ss.hasPermi('fixmanage:asset:edit')")
    @Log(title = "固定资产图片", businessType = BusinessType.DELETE)
    @DeleteMapping("/{imageIds}")
    public AjaxResult remove(@PathVariable Long[] imageIds)
    {
        int rows = assetImageService.deleteAssetImageByImageIds(imageIds);
        AssetAuditLog.success("删除图片", "imageIds=" + Arrays.toString(imageIds), "删除图片数=" + rows);
        return toAjax(rows);
    }
}
