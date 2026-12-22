package com.sciclife.fixmanage.service;

import java.util.List;
import com.sciclife.fixmanage.domain.AssetImage;

/**
 * 固定资产图片 服务层
 * 
 * @author ruoyi
 */
public interface IAssetImageService
{
    /**
     * 查询指定资产的图片集合（按排序序号升序）
     * 
     * @param assetId 资产ID
     * @return 图片集合
     */
    public List<AssetImage> selectAssetImageListByAssetId(Long assetId);

    /**
     * 批量新增图片，追加到该资产图片末尾
     * 
     * @param assetId 资产ID
     * @param images 图片集合（imageUrl 必填，sortNo 忽略，按入参顺序追加）
     * @param operName 操作用户
     * @return 新增行数
     */
    public int insertAssetImages(Long assetId, List<AssetImage> images, String operName);

    /**
     * 保存资产图片关系（全量覆盖：先删除该资产已有图片，再按入参顺序写入）
     * 
     * @param assetId 资产ID
     * @param images 图片集合，传空集合表示清空该资产图片
     * @param operName 操作用户
     * @return 新增行数
     */
    public int saveAssetImages(Long assetId, List<AssetImage> images, String operName);

    /**
     * 批量删除图片
     * 
     * @param imageIds 需要删除的图片ID
     * @return 结果
     */
    public int deleteAssetImageByImageIds(Long[] imageIds);

    /**
     * 批量删除指定资产的全部图片（资产删除时调用）
     * 
     * @param assetIds 需要删除的资产ID
     * @return 结果
     */
    public int deleteAssetImageByAssetIds(Long[] assetIds);

    /**
     * 调整指定资产下的图片排序
     * 
     * @param assetId 目标资产ID
     * @param images 图片集合（imageId 必填且必须属于该资产，sortNo 为空时按入参顺序从1开始）
     * @param operName 操作用户
     * @return 结果
     */
    public int updateAssetImageSort(Long assetId, List<AssetImage> images, String operName);
}
