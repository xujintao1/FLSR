package com.hr.controller;

import com.hr.common.Result;
import com.hr.service.ConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/system/config")
public class ConfigController {

    @Autowired
    private ConfigService configService;

    /**
     * 获取所有配置
     */
    @GetMapping
    public Result<?> getAllConfigs() {
        return Result.success(configService.getAllConfigs());
    }

    /**
     * 获取单个配置
     */
    @GetMapping("/{key}")
    public Result<?> getConfig(@PathVariable String key) {
        return Result.success(configService.getConfig(key));
    }

    /**
     * 批量更新配置
     */
    @PutMapping("/batch")
    public Result<?> batchUpdate(@RequestBody List<Map<String, String>> updates) {
        configService.batchUpdateConfigs(updates);
        return Result.success();
    }
}
