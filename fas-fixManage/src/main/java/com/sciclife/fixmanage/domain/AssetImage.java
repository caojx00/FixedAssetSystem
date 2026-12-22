package com.sciclife.fixmanage.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.sciclife.common.core.domain.BaseEntity;

/**
 * 固定资产图片表 fas_asset_image
 * 
 * @author ruoyi
 */
public class AssetImage extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 图片ID */
    private Long imageId;

    /** 所属资产ID */
    private Long assetId;

    /** 图片地址（相对路径，以 /profile 开头，可通过 http(s)://服务地址/profile/... 直接访问） */
    private String imageUrl;

    /** 图片原始名称 */
    private String imageName;

    /** 排序序号（升序展示） */
    private Integer sortNo;

    public Long getImageId()
    {
        return imageId;
    }

    public void setImageId(Long imageId)
    {
        this.imageId = imageId;
    }

    public Long getAssetId()
    {
        return assetId;
    }

    public void setAssetId(Long assetId)
    {
        this.assetId = assetId;
    }

    @NotBlank(message = "图片地址不能为空")
    @Size(min = 0, max = 500, message = "图片地址长度不能超过500个字符")
    public String getImageUrl()
    {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl)
    {
        this.imageUrl = imageUrl;
    }

    @Size(min = 0, max = 255, message = "图片名称长度不能超过255个字符")
    public String getImageName()
    {
        return imageName;
    }

    public void setImageName(String imageName)
    {
        this.imageName = imageName;
    }

    public Integer getSortNo()
    {
        return sortNo;
    }

    public void setSortNo(Integer sortNo)
    {
        this.sortNo = sortNo;
    }

    @Override
    public String toString()
    {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("imageId", getImageId())
            .append("assetId", getAssetId())
            .append("imageUrl", getImageUrl())
            .append("imageName", getImageName())
            .append("sortNo", getSortNo())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("remark", getRemark())
            .toString();
    }
}
