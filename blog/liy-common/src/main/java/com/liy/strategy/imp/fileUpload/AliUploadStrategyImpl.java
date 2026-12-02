package com.liy.strategy.imp.fileUpload;

import com.aliyun.oss.ClientBuilderConfiguration;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.liy.config.FileConfig;
import com.liy.entity.SystemFileConfig;
import com.liy.enums.file.FileUpdateModelEnum;
import com.liy.exception.BusinessException;
import com.liy.strategy.FileUploadStrategy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

@Service("aliUploadStrategyImpl")
@RequiredArgsConstructor
public class AliUploadStrategyImpl implements FileUploadStrategy {
    private final FileConfig fileConfig;

    private OSS openClient(SystemFileConfig settings) {
        if (settings == null) {
            throw new BusinessException("阿里云存储未配置");
        }
        ClientBuilderConfiguration options = new ClientBuilderConfiguration();
        options.setSupportCname(true);
        options.setVerifySSLEnable(true);
        return new OSSClientBuilder().build(settings.getUrl(), settings.getAccessKey(), settings.getSecretKey(), options);
    }

    @Override
    public String fileUpload(MultipartFile file, String path) {
        SystemFileConfig settings = fileConfig.getFileConfigByEnum(FileUpdateModelEnum.ALI);
        OSS client = openClient(settings);
        try (InputStream input = file.getInputStream()) {
            String key = StorageKeys.newKey(settings.getPath(), path, file);
            client.putObject(settings.getBucket(), key, input);
            return StorageKeys.url(settings.getUrl(), key);
        } catch (IOException e) {
            throw new BusinessException("阿里云上传失败");
        } finally {
            client.shutdown();
        }
    }

    @Override
    public Boolean deleteFile(String... values) {
        SystemFileConfig settings = fileConfig.getFileConfigByEnum(FileUpdateModelEnum.ALI);
        OSS client = openClient(settings);
        try {
            for (String value : values) {
                String key = StorageKeys.objectKey(value, settings.getUrl(), settings.getPath());
                client.deleteObject(settings.getBucket(), key);
            }
            return true;
        } finally {
            client.shutdown();
        }
    }
}
