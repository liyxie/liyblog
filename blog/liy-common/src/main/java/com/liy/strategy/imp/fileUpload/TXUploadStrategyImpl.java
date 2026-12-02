package com.liy.strategy.imp.fileUpload;

import com.liy.config.FileConfig;
import com.liy.entity.SystemFileConfig;
import com.liy.enums.file.FileUpdateModelEnum;
import com.liy.enums.file.TXAreaEnum;
import com.liy.exception.BusinessException;
import com.liy.strategy.FileUploadStrategy;
import com.qcloud.cos.COSClient;
import com.qcloud.cos.ClientConfig;
import com.qcloud.cos.auth.BasicCOSCredentials;
import com.qcloud.cos.http.HttpProtocol;
import com.qcloud.cos.model.ObjectMetadata;
import com.qcloud.cos.region.Region;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

@Service("tXUploadStrategyImpl")
@RequiredArgsConstructor
public class TXUploadStrategyImpl implements FileUploadStrategy {
    private final FileConfig fileConfig;

    private COSClient openClient(SystemFileConfig settings) {
        if (settings == null) {
            throw new BusinessException("腾讯云存储未配置");
        }
        Region region = new Region(TXAreaEnum.getRegion(settings.getArea()));
        ClientConfig options = new ClientConfig(region);
        options.setHttpProtocol(HttpProtocol.https);
        return new COSClient(new BasicCOSCredentials(settings.getAccessKey(), settings.getSecretKey()), options);
    }

    @Override
    public String fileUpload(MultipartFile file, String path) {
        SystemFileConfig settings = fileConfig.getFileConfigByEnum(FileUpdateModelEnum.TX);
        COSClient client = openClient(settings);
        try (InputStream input = file.getInputStream()) {
            String key = StorageKeys.newKey(settings.getPath(), path, file);
            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setContentLength(file.getSize());
            metadata.setContentType(file.getContentType());
            client.putObject(settings.getBucket(), key, input, metadata);
            return StorageKeys.url(settings.getUrl(), key);
        } catch (IOException e) {
            throw new BusinessException("腾讯云上传失败");
        } finally {
            client.shutdown();
        }
    }

    @Override
    public Boolean deleteFile(String... values) {
        SystemFileConfig settings = fileConfig.getFileConfigByEnum(FileUpdateModelEnum.TX);
        COSClient client = openClient(settings);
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
