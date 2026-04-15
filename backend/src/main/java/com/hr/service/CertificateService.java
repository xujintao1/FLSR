package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.AdminCertificate;
import com.hr.mapper.AdminCertificateMapper;
import org.springframework.stereotype.Service;

@Service
public class CertificateService extends ServiceImpl<AdminCertificateMapper, AdminCertificate> {

    public IPage<AdminCertificate> getPage(Page<AdminCertificate> page, String companyName, String creditCode) {
        LambdaQueryWrapper<AdminCertificate> wrapper = new LambdaQueryWrapper<>();
        if (companyName != null && !companyName.isEmpty()) {
            wrapper.like(AdminCertificate::getCompanyName, companyName);
        }
        if (creditCode != null && !creditCode.isEmpty()) {
            wrapper.like(AdminCertificate::getCreditCode, creditCode);
        }
        wrapper.orderByDesc(AdminCertificate::getCreateTime);
        return page(page, wrapper);
    }

    public java.util.List<AdminCertificate> getList(String companyName, String creditCode) {
        LambdaQueryWrapper<AdminCertificate> wrapper = new LambdaQueryWrapper<>();
        if (companyName != null && !companyName.isEmpty()) {
            wrapper.like(AdminCertificate::getCompanyName, companyName);
        }
        if (creditCode != null && !creditCode.isEmpty()) {
            wrapper.like(AdminCertificate::getCreditCode, creditCode);
        }
        wrapper.orderByDesc(AdminCertificate::getCreateTime);
        return list(wrapper);
    }
}
