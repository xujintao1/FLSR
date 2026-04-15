package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.SysConfig;
import com.hr.mapper.SysConfigMapper;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ConfigService extends ServiceImpl<SysConfigMapper, SysConfig> {

    /**
     * 获取所有配置，按组分类
     */
    public Map<String, List<SysConfig>> getAllConfigs() {
        List<SysConfig> configs = list();
        return configs.stream().collect(Collectors.groupingBy(SysConfig::getConfigGroup));
    }

    /**
     * 获取单个配置值
     */
    public String getConfig(String key) {
        SysConfig config = getOne(new LambdaQueryWrapper<SysConfig>()
                .eq(SysConfig::getConfigKey, key));
        return config != null ? config.getConfigValue() : null;
    }

    /**
     * 获取配置值，带默认值
     */
    public String getConfig(String key, String defaultValue) {
        String value = getConfig(key);
        return value != null ? value : defaultValue;
    }

    /**
     * 保存或更新配置
     */
    public void saveConfig(String group, String key, String value) {
        SysConfig config = getOne(new LambdaQueryWrapper<SysConfig>()
                .eq(SysConfig::getConfigKey, key));
        if (config == null) {
            config = new SysConfig();
            config.setConfigGroup(group);
            config.setConfigKey(key);
            config.setConfigValue(value);
            save(config);
        } else {
            config.setConfigValue(value);
            updateById(config);
        }
    }

    /**
     * 批量更新配置
     */
    public void batchUpdateConfigs(List<Map<String, String>> updates) {
        for (Map<String, String> update : updates) {
            saveConfig(update.get("group"), update.get("key"), update.get("value"));
        }
    }
}
