package com.hr.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.AdminWarehouseItem;
import com.hr.mapper.AdminWarehouseItemMapper;
import org.springframework.stereotype.Service;

@Service
public class WarehouseService extends ServiceImpl<AdminWarehouseItemMapper, AdminWarehouseItem> {
}
