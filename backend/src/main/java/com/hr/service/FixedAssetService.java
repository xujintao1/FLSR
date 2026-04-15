package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.FixedAsset;
import com.hr.mapper.FixedAssetMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class FixedAssetService extends ServiceImpl<FixedAssetMapper, FixedAsset> {

    public Page<FixedAsset> getPage(Integer current, Integer size, String assetCategory, String assetNo, 
                                     String assetName, String useDept, String location, String userName) {
        LambdaQueryWrapper<FixedAsset> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(assetCategory)) {
            wrapper.eq(FixedAsset::getAssetCategory, assetCategory);
        }
        if (StringUtils.hasText(assetNo)) {
            wrapper.like(FixedAsset::getAssetNo, assetNo);
        }
        if (StringUtils.hasText(assetName)) {
            wrapper.like(FixedAsset::getAssetName, assetName);
        }
        if (StringUtils.hasText(useDept)) {
            wrapper.like(FixedAsset::getUseDept, useDept);
        }
        if (StringUtils.hasText(location)) {
            wrapper.like(FixedAsset::getLocation, location);
        }
        if (StringUtils.hasText(userName)) {
            wrapper.like(FixedAsset::getUserName, userName);
        }
        wrapper.orderByDesc(FixedAsset::getCreateTime);
        return page(new Page<>(current, size), wrapper);
    }

    public java.util.List<FixedAsset> getList(String assetCategory, String assetNo, String assetName, 
                                               String useDept, String location, String userName) {
        LambdaQueryWrapper<FixedAsset> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(assetCategory)) {
            wrapper.eq(FixedAsset::getAssetCategory, assetCategory);
        }
        if (StringUtils.hasText(assetNo)) {
            wrapper.like(FixedAsset::getAssetNo, assetNo);
        }
        if (StringUtils.hasText(assetName)) {
            wrapper.like(FixedAsset::getAssetName, assetName);
        }
        if (StringUtils.hasText(useDept)) {
            wrapper.like(FixedAsset::getUseDept, useDept);
        }
        if (StringUtils.hasText(location)) {
            wrapper.like(FixedAsset::getLocation, location);
        }
        if (StringUtils.hasText(userName)) {
            wrapper.like(FixedAsset::getUserName, userName);
        }
        wrapper.orderByDesc(FixedAsset::getCreateTime);
        return list(wrapper);
    }
}
