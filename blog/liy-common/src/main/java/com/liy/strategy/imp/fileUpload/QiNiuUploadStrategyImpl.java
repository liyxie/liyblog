package com.liy.strategy.imp.fileUpload;

import com.liy.config.FileConfig;
import com.liy.entity.SystemFileConfig;
import com.liy.enums.file.FileUpdateModelEnum;
import com.liy.enums.file.QiNiuAreaEnum;
import com.liy.exception.BusinessException;
import com.liy.strategy.FileUploadStrategy;
import com.qiniu.common.QiniuException;
import com.qiniu.http.Response;
import com.qiniu.storage.BucketManager;
import com.qiniu.storage.Region;
import com.qiniu.storage.UploadManager;
import com.qiniu.storage.model.BatchStatus;
import com.qiniu.util.Auth;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

@Service("qiNiuUploadStrategyImpl")
@RequiredArgsConstructor
public class QiNiuUploadStrategyImpl implements FileUploadStrategy {
    private final FileConfig fileConfig;
    private volatile Client client;

    private record Client(SystemFileConfig settings, Auth auth, UploadManager uploads, BucketManager buckets) {}

    @Override
    @PostConstruct
    public void init() {
        SystemFileConfig settings = fileConfig.getFileConfigByEnum(FileUpdateModelEnum.QIN);
        if (settings == null || StringUtils.isAnyBlank(settings.getAccessKey(), settings.getSecretKey(),
                settings.getArea(), settings.getBucket(), settings.getUrl())) {
            client = null;
            return;
        }
        Region region = QiNiuAreaEnum.getRegion(settings.getArea());
        if (region == null) {
            client = null;
            return;
        }
        com.qiniu.storage.Configuration configuration = new com.qiniu.storage.Configuration(region);
        Auth auth = Auth.create(settings.getAccessKey(), settings.getSecretKey());
        client = new Client(settings, auth, new UploadManager(configuration), new BucketManager(auth, configuration));
    }

    private Client configuredClient() {
        Client current = client;
        if (current == null) {
            throw new BusinessException("七牛云存储配置不完整");
        }
        return current;
    }

    @Override
    public String fileUpload(MultipartFile file, String path) {
        Client current = configuredClient();
        SystemFileConfig settings = current.settings();
        try (InputStream input = file.getInputStream()) {
            String key = StorageKeys.newKey(settings.getPath(), path, file);
            String token = current.auth().uploadToken(settings.getBucket());
            Response response = current.uploads().put(input, key, token, null, null);
            try {
                if (!response.isOK()) {
                    throw new BusinessException("七牛云上传失败");
                }
                return StorageKeys.url(settings.getUrl(), key);
            } finally {
                response.close();
            }
        } catch (IOException e) {
            throw new BusinessException("七牛云上传失败");
        }
    }

    @Override
    public Boolean deleteFile(String... values) {
        Client current = configuredClient();
        SystemFileConfig settings = current.settings();
        String[] keys = Arrays.stream(values)
                .map(value -> StorageKeys.objectKey(value, settings.getUrl(), settings.getPath())).toArray(String[]::new);
        if (keys.length == 0) {
            return true;
        }
        BucketManager.BatchOperations batch = new BucketManager.BatchOperations();
        batch.addDeleteOp(settings.getBucket(), keys);
        try {
            Response response = current.buckets().batch(batch);
            try {
                BatchStatus[] statuses = response.jsonToObject(BatchStatus[].class);
                return statuses != null && statuses.length == keys.length
                        && Arrays.stream(statuses).allMatch(status -> status.code == 200 || status.code == 612);
            } finally {
                response.close();
            }
        } catch (QiniuException e) {
            throw new BusinessException("七牛云删除失败");
        }
    }
}
