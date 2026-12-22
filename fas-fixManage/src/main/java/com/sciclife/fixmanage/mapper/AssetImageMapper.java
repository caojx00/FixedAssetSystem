package com.sciclife.fixmanage.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.sciclife.fixmanage.domain.AssetImage;

/**
 * 固定资产图片 数据层
 * 
 * @author ruoyi
 */
public interface AssetImageMapper
{
    /**
     * 查询指定资产的图片集合（按排序序号升序）
     * 
     * @param assetId 资产ID
     * @return 图片集合
     */
    public List<AssetImage> selectAssetImageListByAssetId(Long assetId);

    /**
     * 查询指定资产当前最大排序序号
     * 
     * @param assetId 资产ID
     * @return 最大排序序号，无记录时返回 null
     */
    public Integer selectMaxSortNo(Long assetId);

    /**
     * 新增图片
     * 
     * @param assetImage 图片
     * @return 结果
     */
    public int insertAssetImage(AssetImage assetImage);

    /**
     * 更新图片排序序号
     * 
     * @param assetImage 图片（imageId、sortNo 必填）
     * @return 结果
     */
    public int updateAssetImageSort(AssetImage assetImage);

    /**
     * 批量删除图片
     * 
     * @param imageIds 需要删除的图片ID
     * @return 结果
     */
    public int deleteAssetImageByImageIds(Long[] imageIds);

    /**
     * 删除指定资产的全部图片
     * 
     * @param assetId 资产ID
     * @return 结果
     */
    public int deleteAssetImageByAssetId(Long assetId);

    /**
     * 批量删除指定资产的全部图片
     * 
     * @param assetIds 需要删除的资产ID
     * @return 结果
     */
    public int deleteAssetImageByAssetIds(@Param("assetIds") Long[] assetIds);
}
