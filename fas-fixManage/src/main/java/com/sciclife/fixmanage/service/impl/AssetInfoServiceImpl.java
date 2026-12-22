package com.sciclife.fixmanage.service.impl;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.sciclife.common.constant.UserConstants;
import com.sciclife.common.exception.ServiceException;
import com.sciclife.common.utils.StringUtils;
import com.sciclife.fixmanage.audit.AssetAuditLog;
import com.sciclife.fixmanage.domain.AssetInfo;
import com.sciclife.fixmanage.mapper.AssetInfoMapper;
import com.sciclife.fixmanage.service.IAssetImageService;
import com.sciclife.fixmanage.service.IAssetInfoService;

/**
 * 固定资产信息 服务层处理
 * 
 * @author ruoyi
 */
@Service
public class AssetInfoServiceImpl implements IAssetInfoService
{
    /** 所属机构可选值 */
    private static final Set<String> ORG_NAMES = Set.of("总部", "丹东", "铁岭", "盘锦", "锦州", "鞍山", "抚顺");

    /** 位置可选值 */
    private static final Set<String> LOCATIONS = Set.of("银河机房", "嘉里总部", "丹东中支", "铁岭中支", "盘锦中支", "锦州中支", "鞍山中支", "抚顺中支");

    /** 资产类别可选值 */
    private static final Set<String> ASSET_CATEGORIES = Set.of(AssetInfo.CATEGORY_IT, AssetInfo.CATEGORY_NON_IT);

    /** 资产状态可选值 */
    private static final Set<String> ASSET_STATUSES = Set.of("在用", "闲置", "维修中", "待报废", "已报废");

    /** IT类可选资产类型 */
    private static final Set<String> IT_ASSET_TYPES = Set.of("办公设备类", "服务器类", "基础设施类");

    /** 非IT类可选资产类型 */
    private static final Set<String> NON_IT_ASSET_TYPES = Set.of("办公家具", "运输设备", "文体宣传");

    @Autowired
    private AssetInfoMapper assetInfoMapper;

    @Autowired
    private IAssetImageService assetImageService;

    /**
     * 查询固定资产信息集合
     * 
     * @param assetInfo 固定资产信息
     * @return 固定资产信息集合
     */
    @Override
    public List<AssetInfo> selectAssetInfoList(AssetInfo assetInfo)
    {
        return assetInfoMapper.selectAssetInfoList(assetInfo);
    }

    /**
     * 查询统计报表下钻的资产明细集合
     * 
     * @param assetInfo 统计组合条件（资产类别、资产类型、资产状态）及机构、位置筛选条件
     * @return 固定资产信息集合
     */
    @Override
    public List<AssetInfo> selectAssetDetailList(AssetInfo assetInfo)
    {
        return assetInfoMapper.selectAssetDetailList(assetInfo);
    }

    /**
     * 通过资产ID查询固定资产信息
     * 
     * @param assetId 资产ID
     * @return 固定资产信息
     */
    @Override
    public AssetInfo selectAssetInfoByAssetId(Long assetId)
    {
        AssetInfo assetInfo = assetInfoMapper.selectAssetInfoByAssetId(assetId);
        if (StringUtils.isNotNull(assetInfo))
        {
            assetInfo.setImages(assetImageService.selectAssetImageListByAssetId(assetId));
        }
        return assetInfo;
    }

    /**
     * 校验资产编号是否唯一
     * 
     * @param assetInfo 固定资产信息
     * @return 结果
     */
    @Override
    public boolean checkAssetCodeUnique(AssetInfo assetInfo)
    {
        Long assetId = StringUtils.isNull(assetInfo.getAssetId()) ? -1L : assetInfo.getAssetId();
        AssetInfo info = assetInfoMapper.checkAssetCodeUnique(assetInfo.getAssetCode());
        if (StringUtils.isNotNull(info) && info.getAssetId().longValue() != assetId.longValue())
        {
            return UserConstants.NOT_UNIQUE;
        }
        return UserConstants.UNIQUE;
    }

    /**
     * 新增固定资产信息
     * 
     * @param assetInfo 固定资产信息
     * @return 结果
     */
    @Override
    @Transactional
    public int insertAssetInfo(AssetInfo assetInfo)
    {
        normalizeAssetType(assetInfo);
        int rows = assetInfoMapper.insertAssetInfo(assetInfo);
        if (rows > 0 && assetInfo.getImages() != null)
        {
            assetImageService.saveAssetImages(assetInfo.getAssetId(), assetInfo.getImages(), assetInfo.getCreateBy());
        }
        return rows;
    }

    /**
     * 修改固定资产信息
     * 
     * @param assetInfo 固定资产信息
     * @return 结果
     */
    @Override
    @Transactional
    public int updateAssetInfo(AssetInfo assetInfo)
    {
        normalizeAssetType(assetInfo);
        int rows = assetInfoMapper.updateAssetInfo(assetInfo);
        if (assetInfo.getImages() != null)
        {
            assetImageService.saveAssetImages(assetInfo.getAssetId(), assetInfo.getImages(), assetInfo.getUpdateBy());
        }
        return rows;
    }

    /**
     * 批量删除固定资产信息
     * 
     * @param assetIds 需要删除的资产ID
     * @return 结果
     */
    @Override
    @Transactional
    public int deleteAssetInfoByAssetIds(Long[] assetIds)
    {
        assetImageService.deleteAssetImageByAssetIds(assetIds);
        return assetInfoMapper.deleteAssetInfoByAssetIds(assetIds);
    }

    /**
     * 导入固定资产数据
     * 
     * @param assetList 固定资产数据列表
     * @param operName 操作用户
     * @return 导入结果
     */
    @Override
    public String importAsset(List<AssetInfo> assetList, String operName)
    {
        if (StringUtils.isNull(assetList) || assetList.isEmpty())
        {
            throw new ServiceException("导入数据不能为空！");
        }
        int successNum = 0;
        int failureNum = 0;
        StringBuilder successMsg = new StringBuilder();
        StringBuilder failureMsg = new StringBuilder();
        Set<String> importedCodes = new HashSet<String>();
        for (int i = 0; i < assetList.size(); i++)
        {
            AssetInfo asset = assetList.get(i);
            // ExcelUtil 会跳过空行，此处按模板表头占1行推算数据行号
            int rowNum = i + 2;
            List<String> errors = validateImportAsset(asset, importedCodes);
            if (!errors.isEmpty())
            {
                failureNum++;
                failureMsg.append("<br/>第").append(rowNum).append("行（资产编号：")
                        .append(StringUtils.defaultString(asset.getAssetCode(), "空")).append("）：")
                        .append(StringUtils.join(errors, "；"));
                AssetAuditLog.failureBy(operName, "导入", AssetAuditLog.target(asset),
                        "第" + rowNum + "行校验不通过：" + StringUtils.join(errors, "；"));
                continue;
            }
            try
            {
                asset.setAssetId(null);
                asset.setCreateBy(operName);
                normalizeAssetType(asset);
                assetInfoMapper.insertAssetInfo(asset);
                importedCodes.add(asset.getAssetCode());
                successNum++;
                successMsg.append("<br/>").append(successNum).append("、资产 ").append(asset.getAssetCode())
                        .append("（").append(asset.getAssetName()).append("）导入成功");
                AssetAuditLog.successBy(operName, "导入", AssetAuditLog.target(asset), "第" + rowNum + "行导入成功");
            }
            catch (Exception e)
            {
                failureNum++;
                failureMsg.append("<br/>第").append(rowNum).append("行（资产编号：").append(asset.getAssetCode())
                        .append("）导入失败：").append(e.getMessage());
                AssetAuditLog.failureBy(operName, "导入", AssetAuditLog.target(asset),
                        "第" + rowNum + "行导入失败：" + e.getMessage());
            }
        }
        if (successNum > 0)
        {
            successMsg.insert(0, "已成功导入 " + successNum + " 条数据：");
        }
        if (failureNum > 0)
        {
            failureMsg.insert(0, "导入失败 " + failureNum + " 条，明细如下：");
            if (successNum > 0)
            {
                successMsg.append("<br/><br/>");
            }
        }
        String summary = "文件数据行数=" + assetList.size() + ", 成功=" + successNum + ", 失败=" + failureNum;
        if (failureNum > 0)
        {
            AssetAuditLog.failureBy(operName, "导入", "batch", summary);
        }
        else
        {
            AssetAuditLog.successBy(operName, "导入", "batch", summary);
        }
        return successMsg.append(failureMsg).toString();
    }

    /**
     * 校验单行导入数据
     * 
     * @param asset 固定资产信息
     * @param importedCodes 本次导入已成功的资产编号
     * @return 错误信息集合
     */
    private List<String> validateImportAsset(AssetInfo asset, Set<String> importedCodes)
    {
        List<String> errors = new ArrayList<String>();
        asset.setOrgName(StringUtils.trim(asset.getOrgName()));
        asset.setLocation(StringUtils.trim(asset.getLocation()));
        asset.setAssetCategory(StringUtils.trim(asset.getAssetCategory()));
        asset.setAssetType(StringUtils.trim(asset.getAssetType()));
        asset.setAssetName(StringUtils.trim(asset.getAssetName()));
        asset.setAssetCode(StringUtils.trim(asset.getAssetCode()));
        asset.setBrandModel(StringUtils.trim(asset.getBrandModel()));
        asset.setAssetStatus(StringUtils.trim(asset.getAssetStatus()));

        if (StringUtils.isEmpty(asset.getOrgName()))
        {
            errors.add("所属机构不能为空");
        }
        else if (!ORG_NAMES.contains(asset.getOrgName()))
        {
            errors.add("所属机构【" + asset.getOrgName() + "】不在可选范围（总部、丹东、铁岭、盘锦、锦州、鞍山、抚顺）");
        }
        if (StringUtils.isEmpty(asset.getLocation()))
        {
            errors.add("位置不能为空");
        }
        else if (!LOCATIONS.contains(asset.getLocation()))
        {
            errors.add("位置【" + asset.getLocation() + "】不在可选范围（银河机房、嘉里总部、丹东中支、铁岭中支、盘锦中支、锦州中支、鞍山中支、抚顺中支）");
        }

        boolean categoryValid = false;
        if (StringUtils.isEmpty(asset.getAssetCategory()))
        {
            errors.add("资产类别不能为空");
        }
        else if (!ASSET_CATEGORIES.contains(asset.getAssetCategory()))
        {
            errors.add("资产类别【" + asset.getAssetCategory() + "】不在可选范围（IT类、非IT类）");
        }
        else
        {
            categoryValid = true;
        }
        if (StringUtils.isNotEmpty(asset.getAssetType()) && categoryValid)
        {
            if (AssetInfo.CATEGORY_IT.equals(asset.getAssetCategory()) && !IT_ASSET_TYPES.contains(asset.getAssetType()))
            {
                errors.add("资产类型【" + asset.getAssetType() + "】不属于IT类（可选：办公设备类、服务器类、基础设施类）");
            }
            else if (AssetInfo.CATEGORY_NON_IT.equals(asset.getAssetCategory()) && !NON_IT_ASSET_TYPES.contains(asset.getAssetType()))
            {
                errors.add("资产类型【" + asset.getAssetType() + "】不属于非IT类（可选：办公家具、运输设备、文体宣传）");
            }
        }

        if (StringUtils.isEmpty(asset.getAssetName()))
        {
            errors.add("资产名称不能为空");
        }
        if (StringUtils.isEmpty(asset.getAssetCode()))
        {
            errors.add("资产编号不能为空");
        }
        else if (importedCodes.contains(asset.getAssetCode()))
        {
            errors.add("资产编号【" + asset.getAssetCode() + "】在本次导入文件中重复");
        }
        else if (StringUtils.isNotNull(assetInfoMapper.checkAssetCodeUnique(asset.getAssetCode())))
        {
            errors.add("资产编号【" + asset.getAssetCode() + "】已存在");
        }

        if (StringUtils.isEmpty(asset.getAssetStatus()))
        {
            errors.add("资产状态不能为空");
        }
        else if (!ASSET_STATUSES.contains(asset.getAssetStatus()))
        {
            errors.add("资产状态【" + asset.getAssetStatus() + "】不在可选范围（在用、闲置、维修中、待报废、已报废）");
        }
        return errors;
    }

    /**
     * 资产类型需与资产类别匹配，不匹配时统一置空，避免产生无效的资产类型数据
     * 
     * @param assetInfo 固定资产信息
     */
    private void normalizeAssetType(AssetInfo assetInfo)
    {
        String assetType = assetInfo.getAssetType();
        if (StringUtils.isEmpty(assetType))
        {
            assetInfo.setAssetType(null);
            return;
        }
        boolean matched;
        if (AssetInfo.CATEGORY_IT.equals(assetInfo.getAssetCategory()))
        {
            matched = IT_ASSET_TYPES.contains(assetType);
        }
        else if (AssetInfo.CATEGORY_NON_IT.equals(assetInfo.getAssetCategory()))
        {
            matched = NON_IT_ASSET_TYPES.contains(assetType);
        }
        else
        {
            matched = false;
        }
        if (!matched)
        {
            assetInfo.setAssetType(null);
        }
    }
}
