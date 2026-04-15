package com.hr.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.SysRole;
import com.hr.mapper.SysRoleMapper;
import org.springframework.stereotype.Service;

@Service
public class RoleService extends ServiceImpl<SysRoleMapper, SysRole> {
}
