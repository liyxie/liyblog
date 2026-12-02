package com.liy.config;

import com.liy.entity.SystemConfig;
import com.liy.entity.SystemFileConfig;
import com.liy.enums.file.FileUpdateModelEnum;
import com.liy.exception.BusinessException;
import com.liy.mapper.SystemConfigMapper;
import com.liy.mapper.SystemFileConfigMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

@Configuration
@RequiredArgsConstructor
public class FileConfig {
    private final SystemFileConfigMapper systemFileConfigMapper;
    private final SystemConfigMapper systemConfigMapper;

    private record Settings(Map<Integer, SystemFileConfig> providers, Integer selected) {}
    private volatile Settings settings;

    @Value("${file.upload-folder}")
    private String uploadFolder;

    @PostConstruct
    public synchronized void init() {
        Map<Integer, SystemFileConfig> providers = new HashMap<>();
        systemFileConfigMapper.selectList(null).forEach(provider -> providers.put(provider.getId(), provider));
        SystemConfig system = systemConfigMapper.selectOne(null);
        settings = new Settings(Map.copyOf(providers), system == null ? null : system.getFileUploadWay());
    }

    public SystemFileConfig getNowFileConfig() {
        Settings current = settings;
        SystemFileConfig provider = current.selected() == null ? null : current.providers().get(current.selected());
        if (provider == null) {
            throw new BusinessException("文件存储方式未配置");
        }
        return provider;
    }

    public SystemFileConfig getFileConfigByEnum(FileUpdateModelEnum provider) {
        return settings.providers().get(provider.getType());
    }

    public Path getLocalUploadRoot() {
        SystemFileConfig local = getFileConfigByEnum(FileUpdateModelEnum.LOCAL);
        String path = local == null ? null : local.getPath();
        return Path.of(path == null || path.isBlank() ? uploadFolder : path).toAbsolutePath().normalize();
    }

    public String getPath() {
        String path = getNowFileConfig().getPath();
        return path == null ? uploadFolder : path;
    }

    public Integer getNowFileConfigId() {
        return getNowFileConfig().getId();
    }
}
