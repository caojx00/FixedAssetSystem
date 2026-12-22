package com.sciclife.fixmanage.controller;

import java.util.List;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.sciclife.common.annotation.Log;
import com.sciclife.common.core.controller.BaseController;
import com.sciclife.common.core.domain.AjaxResult;
import com.sciclife.common.core.page.TableDataInfo;
import com.sciclife.common.enums.BusinessType;
import com.sciclife.common.utils.poi.ExcelUtil;
import com.sciclife.fixmanage.audit.AssetAuditLog;
import com.sciclife.fixmanage.domain.AssetInfo;
import com.sciclife.fixmanage.domain.AssetStat;
import com.sciclife.fixmanage.service.IAssetInfoService;
import com.sciclife.fixmanage.service.IAssetStatService;

/**
 * 固定资产统计报表操作处理
 * 
 * @author ruoyi
 */
@RestController
@RequestMapping("/fixmanage/assetStat")
public class AssetStatController extends BaseController
{
    @Autowired
    private IAssetStatService assetStatService;

    @Autowired
    private IAssetInfoService assetInfoService;

    /**
     * 获取统计报表数据（按资产类别、资产类型、资产状态的组合汇总采购价格与资产原值）
     */
    @PreAuthorize("@ss.hasPermi('fixmanage:assetStat:list')")
    @GetMapping("/list")
    public AjaxResult list(AssetStat assetStat)
    {
        return success(assetStatService.selectAssetStatList(assetStat));
    }

    /**
     * 获取统计组合下钻的资产明细列表
     */
    @PreAuthorize("@ss.hasPermi('fixmanage:assetStat:list')")
    @GetMapping("/detail")
    public TableDataInfo detail(AssetInfo assetInfo)
    {
        startPage();
        List<AssetInfo> list = assetInfoService.selectAssetDetailList(assetInfo);
        return getDataTable(list);
    }

    /**
     * 导出统计报表
     */
    @PreAuthorize("@ss.hasPermi('fixmanage:assetStat:export')")
    @Log(title = "资产统计", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, AssetStat assetStat)
    {
        List<AssetStat> list = assetStatService.selectAssetStatList(assetStat);
        ExcelUtil<AssetStat> util = new ExcelUtil<AssetStat>(AssetStat.class);
        util.exportExcel(response, list, "资产统计");
        AssetAuditLog.success("导出", "资产统计报表", "导出统计行数=" + list.size()
                + ", 条件：机构=" + assetStat.getOrgName() + ", 位置=" + assetStat.getLocation());
    }
}
