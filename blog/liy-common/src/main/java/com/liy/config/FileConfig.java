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
import java.util.Objects;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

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

    /**
     * 将完整URL剥离已知域名前缀，只保留相对路径，用于保存到数据库前处理
     * 若传入的已是相对路径或外部链接（不在配置域名内），则直接返回
     * @param url 可能包含域名的完整URL
     * @return 剥离域名后的路径
     */
    public String stripDomain(String url) {
        if (url == null || url.isEmpty()) return url;
        if (!url.startsWith("http://") && !url.startsWith("https://")) return url;
        String longest = "";
        for (SystemFileConfig provider : settings.providers().values()) {
            String base = provider.getUrl();
            if ((base == null || base.isBlank()) && Objects.equals(provider.getId(), FileUpdateModelEnum.LOCAL.getType())
                    && RequestContextHolder.getRequestAttributes() != null) {
                base = publicBase(provider);
            }
            if (base == null || base.isBlank()) continue;
            String prefix = base.replaceAll("/+$", "") + "/";
            if (url.startsWith(prefix) && prefix.length() > longest.length()) longest = prefix;
        }
        return url.substring(longest.length());
    }

    /**
     * 对逗号分隔的多个URL批量剥离域名（用于 imgUrl 等字段）
     */
    public String stripDomainMulti(String urls) {
        if (urls == null || urls.isEmpty()) return urls;
        String[] parts = urls.split(",");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) sb.append(",");
            sb.append(stripDomain(parts[i].trim()));
        }
        return sb.toString();
    }

    /**
     * 使用当前激活的文件存储配置，将路径拼接为完整URL
     * 若传入的已是完整URL（http/https 开头），则直接返回（兼容外部链接）
     * @param path 文件相对路径
     * @return 完整访问URL
     */
    public String buildUrl(String path) {
        if (path == null || path.isEmpty()) return path;
        if (path.startsWith("http://") || path.startsWith("https://")) return path;
        Settings current = settings;
        return buildUrl(current.selected() == null ? null : current.providers().get(current.selected()), path);
    }

    /**
     * 按 b_system_file_config.typeName 精确匹配配置，将路径拼接为完整URL
     * 主要用于 b_resource 查询时，通过 platform 字段准确对应各平台域名
     * @param typeName 平台类型名（对应 b_system_file_config.type_name）
     * @param path     文件相对路径
     * @return 完整访问URL
     */
    public String buildUrlByTypeName(String typeName, String path) {
        if (path == null || path.isEmpty()) return path;
        if (path.startsWith("http://") || path.startsWith("https://")) return path;
        SystemFileConfig config = settings.providers().values().stream()
                .filter(c -> typeName != null && typeName.equals(c.getTypeName()))
                .findFirst()
                .orElse(null);
        return config == null ? buildUrl(path) : buildUrl(config, path);
    }

    public String publicBase(SystemFileConfig provider) {
        String base = provider.getUrl();
        if ((base == null || base.isBlank()) && Objects.equals(provider.getId(), FileUpdateModelEnum.LOCAL.getType())) {
            return ServletUriComponentsBuilder.fromCurrentContextPath().path("/img").toUriString();
        }
        return base;
    }

    public String buildUrl(SystemFileConfig provider, String key) {
        String base = provider == null ? null : publicBase(provider);
        return base == null || base.isBlank() ? key : base.replaceAll("/+$", "") + "/" + key.replaceFirst("^/+", "");
    }
}
