package com.sciclife.fixmanage.controller;

import java.util.List;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.sciclife.common.annotation.Log;
import com.sciclife.common.core.controller.BaseController;
import com.sciclife.common.core.domain.AjaxResult;
import com.sciclife.common.core.page.TableDataInfo;
import com.sciclife.common.enums.BusinessType;
import com.sciclife.common.utils.poi.ExcelUtil;
import com.sciclife.fixmanage.audit.AssetAuditLog;
import com.sciclife.fixmanage.domain.AssetInfo;
import com.sciclife.fixmanage.service.IAssetInfoService;

/**
 * 固定资产信息操作处理
 * 
 * @author ruoyi
 */
@RestController
@RequestMapping("/fixmanage/asset")
public class AssetInfoController extends BaseController
{
    @Autowired
    private IAssetInfoService assetInfoService;

    /**
     * 获取固定资产列表
     */
    @PreAuthorize("@ss.hasPermi('fixmanage:asset:list')")
    @GetMapping("/list")
    public TableDataInfo list(AssetInfo assetInfo)
    {
        startPage();
        List<AssetInfo> list = assetInfoService.selectAssetInfoList(assetInfo);
        return getDataTable(list);
    }

    /**
     * 根据资产ID获取详细信息
     */
    @PreAuthorize("@ss.hasPermi('fixmanage:asset:query')")
    @GetMapping(value = "/{assetId}")
    public AjaxResult getInfo(@PathVariable Long assetId)
    {
        return success(assetInfoService.selectAssetInfoByAssetId(assetId));
    }

    /**
     * 新增固定资产
     */
    @PreAuthorize("@ss.hasPermi('fixmanage:asset:add')")
    @Log(title = "固定资产管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody AssetInfo assetInfo)
    {
        if (!assetInfoService.checkAssetCodeUnique(assetInfo))
        {
            AssetAuditLog.failure("新增", AssetAuditLog.target(assetInfo), "资产编号已存在，新增被拒绝");
            return error("新增资产'" + assetInfo.getAssetName() + "'失败，资产编号已存在");
        }
        assetInfo.setCreateBy(getUsername());
        int rows = assetInfoService.insertAssetInfo(assetInfo);
        if (rows > 0)
        {
            AssetAuditLog.success("新增", AssetAuditLog.target(assetInfo), "新增资产成功");
        }
        else
        {
            AssetAuditLog.failure("新增", AssetAuditLog.target(assetInfo), "新增资产失败，影响行数为0");
        }
        return toAjax(rows);
    }

    /**
     * 修改固定资产
     */
    @PreAuthorize("@ss.hasPermi('fixmanage:asset:edit')")
    @Log(title = "固定资产管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody AssetInfo assetInfo)
    {
        if (!assetInfoService.checkAssetCodeUnique(assetInfo))
        {
            AssetAuditLog.failure("修改", AssetAuditLog.target(assetInfo), "资产编号已存在，修改被拒绝");
            return error("修改资产'" + assetInfo.getAssetName() + "'失败，资产编号已存在");
        }
        assetInfo.setUpdateBy(getUsername());
        int rows = assetInfoService.updateAssetInfo(assetInfo);
        if (rows > 0)
        {
            AssetAuditLog.success("修改", AssetAuditLog.target(assetInfo), "修改资产成功");
        }
        else
        {
            AssetAuditLog.failure("修改", AssetAuditLog.target(assetInfo), "修改资产失败，影响行数为0");
        }
        return toAjax(rows);
    }

    /**
     * 删除固定资产
     */
    @PreAuthorize("@ss.hasPermi('fixmanage:asset:remove')")
    @Log(title = "固定资产管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{assetIds}")
    public AjaxResult remove(@PathVariable Long[] assetIds)
    {
        int rows = assetInfoService.deleteAssetInfoByAssetIds(assetIds);
        if (rows > 0)
        {
            AssetAuditLog.success("删除", AssetAuditLog.target(assetIds), "删除成功，影响行数=" + rows);
        }
        else
        {
            AssetAuditLog.failure("删除", AssetAuditLog.target(assetIds), "删除失败，影响行数为0");
        }
        return toAjax(rows);
    }

    /**
     * 导入固定资产数据
     */
    @PreAuthorize("@ss.hasPermi('fixmanage:asset:import')")
    @Log(title = "固定资产管理", businessType = BusinessType.IMPORT)
    @PostMapping("/importData")
    public AjaxResult importData(MultipartFile file) throws Exception
    {
        try
        {
            ExcelUtil<AssetInfo> util = new ExcelUtil<AssetInfo>(AssetInfo.class);
            List<AssetInfo> assetList = util.importExcel(file.getInputStream());
            String message = assetInfoService.importAsset(assetList, getUsername());
            return success(message);
        }
        catch (Exception e)
        {
            AssetAuditLog.failure("导入", "file=" + file.getOriginalFilename(), "导入异常：" + e.getMessage());
            throw e;
        }
    }

    /**
     * 导出固定资产列表（按查询条件导出全部命中数据）
     */
    @PreAuthorize("@ss.hasPermi('fixmanage:asset:export')")
    @Log(title = "固定资产管理", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, AssetInfo assetInfo)
    {
        List<AssetInfo> list = assetInfoService.selectAssetInfoList(assetInfo);
        ExcelUtil<AssetInfo> util = new ExcelUtil<AssetInfo>(AssetInfo.class);
        util.exportExcel(response, list, "固定资产数据");
        AssetAuditLog.success("导出", "资产列表", "导出记录数=" + list.size()
                + ", 条件：机构=" + assetInfo.getOrgName() + ", 位置=" + assetInfo.getLocation()
                + ", 类别=" + assetInfo.getAssetCategory() + ", 类型=" + assetInfo.getAssetType()
                + ", 状态=" + assetInfo.getAssetStatus());
    }

    /**
     * 下载导入模板
     */
    @PreAuthorize("@ss.hasPermi('fixmanage:asset:import')")
    @Log(title = "固定资产管理", businessType = BusinessType.EXPORT)
    @PostMapping("/importTemplate")
    public void importTemplate(HttpServletResponse response)
    {
        ExcelUtil<AssetInfo> util = new ExcelUtil<AssetInfo>(AssetInfo.class);
        util.importTemplateExcel(response, "固定资产数据");
    }
}
