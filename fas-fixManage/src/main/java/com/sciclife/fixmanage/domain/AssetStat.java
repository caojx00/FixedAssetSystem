package com.sciclife.fixmanage.domain;

import java.math.BigDecimal;
import java.util.List;
import com.sciclife.common.annotation.Excel;
import com.sciclife.common.core.domain.BaseEntity;

/**
 * 固定资产统计报表 fas_asset_info
 * 
 * @author ruoyi
 */
public class AssetStat extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 资产类别 */
    @Excel(name = "资产类别", sort = 1)
    private String assetCategory;

    /** 资产类型 */
    @Excel(name = "资产类型", sort = 2)
    private String assetType;

    /** 资产状态 */
    @Excel(name = "资产状态", sort = 3)
    private String assetStatus;

    /** 资产数量 */
    @Excel(name = "资产数量", sort = 4, cellType = Excel.ColumnType.NUMERIC, isStatistics = true)
    private Long assetCount;

    /** 采购价格合计 */
    @Excel(name = "采购价格合计", sort = 5, cellType = Excel.ColumnType.NUMERIC, isStatistics = true, width = 20)
    private BigDecimal purchasePriceTotal;

    /** 资产原值合计 */
    @Excel(name = "资产原值合计", sort = 6, cellType = Excel.ColumnType.NUMERIC, isStatistics = true, width = 20)
    private BigDecimal originalValueTotal;

    /** 所属机构（查询条件） */
    private String orgName;

    /** 位置（查询条件） */
    private String location;

    /** 资产状态（查询条件，支持多选） */
    private List<String> assetStatusList;

    public String getAssetCategory()
    {
        return assetCategory;
    }

    public void setAssetCategory(String assetCategory)
    {
        this.assetCategory = assetCategory;
    }

    public String getAssetType()
    {
        return assetType;
    }

    public void setAssetType(String assetType)
    {
        this.assetType = assetType;
    }

    public String getAssetStatus()
    {
        return assetStatus;
    }

    public void setAssetStatus(String assetStatus)
    {
        this.assetStatus = assetStatus;
    }

    public Long getAssetCount()
    {
        return assetCount;
    }

    public void setAssetCount(Long assetCount)
    {
        this.assetCount = assetCount;
    }

    public BigDecimal getPurchasePriceTotal()
    {
        return purchasePriceTotal;
    }

    public void setPurchasePriceTotal(BigDecimal purchasePriceTotal)
    {
        this.purchasePriceTotal = purchasePriceTotal;
    }

    public BigDecimal getOriginalValueTotal()
    {
        return originalValueTotal;
    }

    public void setOriginalValueTotal(BigDecimal originalValueTotal)
    {
        this.originalValueTotal = originalValueTotal;
    }

    public String getOrgName()
    {
        return orgName;
    }

    public void setOrgName(String orgName)
    {
        this.orgName = orgName;
    }

    public String getLocation()
    {
        return location;
    }

    public void setLocation(String location)
    {
        this.location = location;
    }

    public List<String> getAssetStatusList()
    {
        return assetStatusList;
    }

    public void setAssetStatusList(List<String> assetStatusList)
    {
        this.assetStatusList = assetStatusList;
    }
}
