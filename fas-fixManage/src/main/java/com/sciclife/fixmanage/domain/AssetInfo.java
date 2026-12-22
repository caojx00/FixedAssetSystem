package com.sciclife.fixmanage.domain;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.sciclife.common.annotation.Excel;
import com.sciclife.common.core.domain.BaseEntity;

/**
 * 固定资产信息表 fas_asset_info
 * 
 * @author ruoyi
 */
public class AssetInfo extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 资产类别-IT类 */
    public static final String CATEGORY_IT = "IT类";

    /** 资产类别-非IT类 */
    public static final String CATEGORY_NON_IT = "非IT类";

    /** 资产ID */
    private Long assetId;

    /** 所属机构 */
    @Excel(name = "所属机构", sort = 1)
    private String orgName;

    /** 位置 */
    @Excel(name = "位置", sort = 2)
    private String location;

    /** 资产类别 */
    @Excel(name = "资产类别", sort = 3)
    private String assetCategory;

    /** 资产类型（IT类：办公设备类 服务器类 基础设施类；非IT类：办公家具 运输设备 文体宣传） */
    @Excel(name = "资产类型", sort = 4)
    private String assetType;

    /** 资产名称 */
    @Excel(name = "资产名称", sort = 5, width = 20)
    private String assetName;

    /** 资产编号 */
    @Excel(name = "资产编号", sort = 6, width = 20)
    private String assetCode;

    /** 厂牌型号 */
    @Excel(name = "厂牌型号", sort = 7, width = 20)
    private String brandModel;

    /** 采购日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "采购日期", sort = 8, width = 14, dateFormat = "yyyy-MM-dd")
    private Date purchaseDate;

    /** 采购价格 */
    @Excel(name = "采购价格", sort = 9)
    private BigDecimal purchasePrice;

    /** 资产原值 */
    @Excel(name = "资产原值", sort = 10)
    private BigDecimal originalValue;

    /** 资产状态 */
    @Excel(name = "资产状态", sort = 11)
    private String assetStatus;

    /** 资产图片集合（非数据库字段，新增/修改资产时一并保存；为 null 表示不改动图片） */
    private List<AssetImage> images;

    public Long getAssetId()
    {
        return assetId;
    }

    public void setAssetId(Long assetId)
    {
        this.assetId = assetId;
    }

    @NotBlank(message = "所属机构不能为空")
    @Size(min = 0, max = 64, message = "所属机构长度不能超过64个字符")
    public String getOrgName()
    {
        return orgName;
    }

    public void setOrgName(String orgName)
    {
        this.orgName = orgName;
    }

    @NotBlank(message = "位置不能为空")
    @Size(min = 0, max = 64, message = "位置长度不能超过64个字符")
    public String getLocation()
    {
        return location;
    }

    public void setLocation(String location)
    {
        this.location = location;
    }

    @NotBlank(message = "资产类别不能为空")
    @Size(min = 0, max = 32, message = "资产类别长度不能超过32个字符")
    public String getAssetCategory()
    {
        return assetCategory;
    }

    public void setAssetCategory(String assetCategory)
    {
        this.assetCategory = assetCategory;
    }

    @Size(min = 0, max = 32, message = "资产类型长度不能超过32个字符")
    public String getAssetType()
    {
        return assetType;
    }

    public void setAssetType(String assetType)
    {
        this.assetType = assetType;
    }

    @NotBlank(message = "资产名称不能为空")
    @Size(min = 0, max = 128, message = "资产名称长度不能超过128个字符")
    public String getAssetName()
    {
        return assetName;
    }

    public void setAssetName(String assetName)
    {
        this.assetName = assetName;
    }

    @NotBlank(message = "资产编号不能为空")
    @Size(min = 0, max = 64, message = "资产编号长度不能超过64个字符")
    public String getAssetCode()
    {
        return assetCode;
    }

    public void setAssetCode(String assetCode)
    {
        this.assetCode = assetCode;
    }

    @Size(min = 0, max = 128, message = "厂牌型号长度不能超过128个字符")
    public String getBrandModel()
    {
        return brandModel;
    }

    public void setBrandModel(String brandModel)
    {
        this.brandModel = brandModel;
    }

    public Date getPurchaseDate()
    {
        return purchaseDate;
    }

    public void setPurchaseDate(Date purchaseDate)
    {
        this.purchaseDate = purchaseDate;
    }

    public BigDecimal getPurchasePrice()
    {
        return purchasePrice;
    }

    public void setPurchasePrice(BigDecimal purchasePrice)
    {
        this.purchasePrice = purchasePrice;
    }

    public BigDecimal getOriginalValue()
    {
        return originalValue;
    }

    public void setOriginalValue(BigDecimal originalValue)
    {
        this.originalValue = originalValue;
    }

    @NotBlank(message = "资产状态不能为空")
    @Size(min = 0, max = 32, message = "资产状态长度不能超过32个字符")
    public String getAssetStatus()
    {
        return assetStatus;
    }

    public void setAssetStatus(String assetStatus)
    {
        this.assetStatus = assetStatus;
    }

    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    public List<AssetImage> getImages()
    {
        return images;
    }

    public void setImages(List<AssetImage> images)
    {
        this.images = images;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("assetId", getAssetId())
            .append("orgName", getOrgName())
            .append("location", getLocation())
            .append("assetCategory", getAssetCategory())
            .append("assetType", getAssetType())
            .append("assetName", getAssetName())
            .append("assetCode", getAssetCode())
            .append("brandModel", getBrandModel())
            .append("purchaseDate", getPurchaseDate())
            .append("purchasePrice", getPurchasePrice())
            .append("originalValue", getOriginalValue())
            .append("assetStatus", getAssetStatus())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("remark", getRemark())
            .toString();
    }
}
