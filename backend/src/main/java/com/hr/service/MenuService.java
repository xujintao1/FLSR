package com.hr.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.SysMenu;
import com.hr.mapper.SysMenuMapper;
import org.springframework.stereotype.Service;

@Service
public class MenuService extends ServiceImpl<SysMenuMapper, SysMenu> {
}
