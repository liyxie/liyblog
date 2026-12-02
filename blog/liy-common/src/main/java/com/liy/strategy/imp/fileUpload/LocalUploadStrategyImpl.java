package com.liy.strategy.imp.fileUpload;

import com.liy.config.FileConfig;
import com.liy.entity.SystemFileConfig;
import com.liy.enums.file.FileUpdateModelEnum;
import com.liy.exception.BusinessException;
import com.liy.strategy.FileUploadStrategy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;

@Service("localUploadStrategyImpl")
@RequiredArgsConstructor
public class LocalUploadStrategyImpl implements FileUploadStrategy {
    private final FileConfig fileConfig;

    private String publicBase() {
        SystemFileConfig local = fileConfig.getFileConfigByEnum(FileUpdateModelEnum.LOCAL);
        if (local != null && local.getUrl() != null && !local.getUrl().isBlank()) {
            return local.getUrl();
        }
        return ServletUriComponentsBuilder.fromCurrentContextPath().path("/img").toUriString();
    }

    @Override
    public String fileUpload(MultipartFile file, String path) {
        String base = publicBase();
        try {
            String key = StorageKeys.newKey("", path, file);
            Path root = Files.createDirectories(fileConfig.getLocalUploadRoot()).toRealPath();
            Path directory = Files.createDirectories(root.resolve(key).getParent()).toRealPath();
            if (!directory.startsWith(root)) {
                throw new BusinessException("文件目录无效");
            }
            Path target = directory.resolve(Path.of(key).getFileName());
            try {
                file.transferTo(target);
            } catch (IOException e) {
                Files.deleteIfExists(target);
                throw e;
            }
            return StorageKeys.url(base, key);
        } catch (IOException e) {
            throw new BusinessException("本地文件上传失败");
        }
    }

    @Override
    public Boolean deleteFile(String... keys) {
        try {
            Path directory = fileConfig.getLocalUploadRoot();
            String base = publicBase();
            for (String value : keys) {
                String key = StorageKeys.objectKey(value, base, "");
                Path file = directory.resolve(key);
                if (!Files.exists(file, LinkOption.NOFOLLOW_LINKS)) {
                    continue;
                }
                if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)
                        || !file.toRealPath().startsWith(directory.toRealPath())) {
                    throw new BusinessException("文件路径无效");
                }
                Files.deleteIfExists(file);
            }
            return true;
        } catch (IOException e) {
            throw new BusinessException("本地文件删除失败");
        }
    }
}
