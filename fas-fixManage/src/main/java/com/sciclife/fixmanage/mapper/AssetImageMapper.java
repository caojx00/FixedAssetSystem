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
     * 按图片ID批量查询图片归属（只返回 image_id、asset_id），用于排序前的归属校验
     * 
     * @param imageIds 图片ID集合
     * @return 图片归属集合
     */
    public List<AssetImage> selectAssetImageOwnersByImageIds(@Param("imageIds") List<Long> imageIds);

    /**
     * 新增图片
     * 
     * @param assetImage 图片
     * @return 结果
     */
    public int insertAssetImage(AssetImage assetImage);

    /**
     * 更新图片排序序号（带资产ID条件，保证只能改动该资产下的图片）
     * 
     * @param assetImage 图片（imageId、assetId、sortNo 必填）
     * @return 结果
     */
    public int updateAssetImageSort(AssetImage assetImage);

    /**
     * 将指定资产下若干图片的排序序号临时平移为负数，避免与唯一索引 (asset_id, sort_no) 冲突
     * 
     * @param assetId 资产ID
     * @param imageIds 图片ID集合
     * @return 结果
     */
    public int shiftAssetImageSortNo(@Param("assetId") Long assetId, @Param("imageIds") List<Long> imageIds);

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
