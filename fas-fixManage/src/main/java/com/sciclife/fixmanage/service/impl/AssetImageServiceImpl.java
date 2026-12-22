package com.sciclife.fixmanage.service.impl;

import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.sciclife.common.constant.Constants;
import com.sciclife.common.exception.ServiceException;
import com.sciclife.common.utils.StringUtils;
import com.sciclife.fixmanage.domain.AssetImage;
import com.sciclife.fixmanage.mapper.AssetImageMapper;
import com.sciclife.fixmanage.mapper.AssetInfoMapper;
import com.sciclife.fixmanage.service.IAssetImageService;

/**
 * 固定资产图片 服务层处理
 * 
 * @author ruoyi
 */
@Service
public class AssetImageServiceImpl implements IAssetImageService
{
    /** 图片地址最大长度，与 fas_asset_image.image_url 字段长度一致 */
    private static final int MAX_URL_LENGTH = 500;

    /** 图片名称最大长度，与 fas_asset_image.image_name 字段长度一致 */
    private static final int MAX_NAME_LENGTH = 255;

    /** 若依本地上传资源的访问前缀，上传接口返回的地址统一以该前缀开头 */
    private static final String RESOURCE_PREFIX = Constants.RESOURCE_PREFIX + "/";

    @Autowired
    private AssetImageMapper assetImageMapper;

    @Autowired
    private AssetInfoMapper assetInfoMapper;

    /**
     * 查询指定资产的图片集合（按排序序号升序）
     * 
     * @param assetId 资产ID
     * @return 图片集合
     */
    @Override
    public List<AssetImage> selectAssetImageListByAssetId(Long assetId)
    {
        if (assetId == null)
        {
            return new ArrayList<AssetImage>();
        }
        return assetImageMapper.selectAssetImageListByAssetId(assetId);
    }

    /**
     * 批量新增图片，追加到该资产图片末尾
     * 
     * @param assetId 资产ID
     * @param images 图片集合
     * @param operName 操作用户
     * @return 新增行数
     */
    @Override
    @Transactional
    public int insertAssetImages(Long assetId, List<AssetImage> images, String operName)
    {
        // 先对资产行加锁，使同一资产的取号与插入串行，避免并发追加拿到相同 sortNo
        lockAsset(assetId);
        Integer maxSortNo = assetImageMapper.selectMaxSortNo(assetId);
        List<AssetImage> prepared = prepareImages(assetId, images, maxSortNo == null ? 0 : maxSortNo, operName);
        if (prepared.isEmpty())
        {
            throw new ServiceException("图片不能为空");
        }
        for (AssetImage image : prepared)
        {
            assetImageMapper.insertAssetImage(image);
        }
        return prepared.size();
    }

    /**
     * 保存资产图片关系（全量覆盖：先删除该资产已有图片，再按入参顺序写入）
     * 
     * @param assetId 资产ID
     * @param images 图片集合，传空集合表示清空该资产图片
     * @param operName 操作用户
     * @return 新增行数
     */
    @Override
    @Transactional
    public int saveAssetImages(Long assetId, List<AssetImage> images, String operName)
    {
        lockAsset(assetId);
        // 先校验地址再删除，避免非法地址导致已有图片被清空
        List<AssetImage> prepared = prepareImages(assetId, images, 0, operName);
        assetImageMapper.deleteAssetImageByAssetId(assetId);
        for (AssetImage image : prepared)
        {
            assetImageMapper.insertAssetImage(image);
        }
        return prepared.size();
    }

    /**
     * 批量删除图片
     * 
     * @param imageIds 需要删除的图片ID
     * @return 结果
     */
    @Override
    public int deleteAssetImageByImageIds(Long[] imageIds)
    {
        if (imageIds == null || imageIds.length == 0)
        {
            throw new ServiceException("图片ID不能为空");
        }
        return assetImageMapper.deleteAssetImageByImageIds(imageIds);
    }

    /**
     * 批量删除指定资产的全部图片（资产删除时调用）
     * 
     * @param assetIds 需要删除的资产ID
     * @return 结果
     */
    @Override
    public int deleteAssetImageByAssetIds(Long[] assetIds)
    {
        if (assetIds == null || assetIds.length == 0)
        {
            return 0;
        }
        return assetImageMapper.deleteAssetImageByAssetIds(assetIds);
    }

    /**
     * 调整指定资产下的图片排序
     * 
     * @param assetId 目标资产ID
     * @param images 图片集合（imageId 必填且必须属于该资产，sortNo 为空时按入参顺序从1开始）
     * @param operName 操作用户
     * @return 结果
     */
    @Override
    @Transactional
    public int updateAssetImageSort(Long assetId, List<AssetImage> images, String operName)
    {
        if (assetId == null)
        {
            throw new ServiceException("资产ID不能为空");
        }
        if (images == null || images.isEmpty())
        {
            throw new ServiceException("排序数据不能为空");
        }
        // 资产行锁：排序与同一资产的追加/覆盖串行执行，避免序号竞争
        lockAsset(assetId);
        List<Long> imageIds = new ArrayList<Long>();
        for (AssetImage image : images)
        {
            if (image == null || image.getImageId() == null)
            {
                throw new ServiceException("图片ID不能为空");
            }
            if (imageIds.contains(image.getImageId()))
            {
                throw new ServiceException("同一图片不能重复排序，imageId=" + image.getImageId());
            }
            imageIds.add(image.getImageId());
        }
        // 归属校验：只要有一张图片不属于该资产，整单拒绝
        checkImageOwnership(assetId, imageIds);
        // 先整体平移为负数，规避唯一约束 (asset_id, sort_no) 在交换序号时的瞬时冲突
        assetImageMapper.shiftAssetImageSortNo(assetId, imageIds);
        int rows = 0;
        int index = 0;
        try
        {
            for (AssetImage image : images)
            {
                index++;
                AssetImage update = new AssetImage();
                update.setImageId(image.getImageId());
                update.setAssetId(assetId);
                update.setSortNo(image.getSortNo() == null ? index : image.getSortNo());
                update.setUpdateBy(operName);
                rows += assetImageMapper.updateAssetImageSort(update);
            }
        }
        catch (DataIntegrityViolationException e)
        {
            throw new ServiceException("排序号重复，同一资产内每张图片的排序序号不能相同");
        }
        if (rows != images.size())
        {
            throw new ServiceException("图片排序未全部生效，影响行数=" + rows + "，已回滚");
        }
        return rows;
    }

    /**
     * 按资产ID加行锁，资产不存在时直接报错
     * 
     * @param assetId 资产ID
     */
    private void lockAsset(Long assetId)
    {
        if (assetId == null)
        {
            throw new ServiceException("资产ID不能为空");
        }
        if (assetInfoMapper.lockAssetInfoByAssetId(assetId) == null)
        {
            throw new ServiceException("资产不存在，资产ID=" + assetId);
        }
    }

    /**
     * 校验图片归属：任一图片不存在或不属于目标资产时整单拒绝
     * 
     * @param assetId 目标资产ID
     * @param imageIds 图片ID集合
     */
    private void checkImageOwnership(Long assetId, List<Long> imageIds)
    {
        List<AssetImage> owners = assetImageMapper.selectAssetImageOwnersByImageIds(imageIds);
        if (owners.size() != imageIds.size())
        {
            throw new ServiceException("图片不存在或已删除，请刷新后重试");
        }
        for (AssetImage owner : owners)
        {
            if (!assetId.equals(owner.getAssetId()))
            {
                throw new ServiceException("图片不属于该资产，imageId=" + owner.getImageId()
                        + "，实际归属资产ID=" + owner.getAssetId() + "，排序被拒绝");
            }
        }
    }

    /**
     * 校验并组装待入库的图片数据，排序序号按入参顺序从 startSortNo 递增
     * 
     * @param assetId 资产ID
     * @param images 图片集合
     * @param startSortNo 起始排序序号（组装时在此基础上递增）
     * @param operName 操作用户
     * @return 组装后的图片集合
     */
    private List<AssetImage> prepareImages(Long assetId, List<AssetImage> images, int startSortNo, String operName)
    {
        List<AssetImage> prepared = new ArrayList<AssetImage>();
        if (images == null || images.isEmpty())
        {
            return prepared;
        }
        int sortNo = startSortNo;
        for (AssetImage image : images)
        {
            if (image == null)
            {
                continue;
            }
            String imageUrl = normalizeImageUrl(image.getImageUrl());
            AssetImage target = new AssetImage();
            target.setAssetId(assetId);
            target.setImageUrl(imageUrl);
            target.setImageName(resolveImageName(image.getImageName(), imageUrl));
            target.setSortNo(++sortNo);
            target.setRemark(image.getRemark());
            target.setCreateBy(operName);
            prepared.add(target);
        }
        return prepared;
    }

    /**
     * 规整图片地址：仅保留 /profile 开头的相对路径，兼容通用上传接口返回的完整 URL
     * 
     * @param imageUrl 图片地址
     * @return 规整后的相对路径
     */
    private String normalizeImageUrl(String imageUrl)
    {
        String url = StringUtils.trim(imageUrl);
        if (StringUtils.isEmpty(url))
        {
            throw new ServiceException("图片地址不能为空");
        }
        int index = url.indexOf(RESOURCE_PREFIX);
        if (index < 0)
        {
            throw new ServiceException("图片地址不合法：" + url + "，请使用通用上传接口返回的地址");
        }
        String relativeUrl = url.substring(index);
        if (relativeUrl.length() > MAX_URL_LENGTH)
        {
            throw new ServiceException("图片地址长度不能超过" + MAX_URL_LENGTH + "个字符");
        }
        return relativeUrl;
    }

    /**
     * 规整图片名称，未传时取地址中的文件名
     * 
     * @param imageName 图片名称
     * @param imageUrl 图片地址
     * @return 图片名称
     */
    private String resolveImageName(String imageName, String imageUrl)
    {
        String name = StringUtils.trim(imageName);
        if (StringUtils.isEmpty(name))
        {
            name = StringUtils.substringAfterLast(imageUrl, "/");
        }
        if (name.length() > MAX_NAME_LENGTH)
        {
            name = name.substring(name.length() - MAX_NAME_LENGTH);
        }
        return name;
    }
}
