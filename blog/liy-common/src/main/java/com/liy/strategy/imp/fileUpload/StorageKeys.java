package com.liy.strategy.imp.fileUpload;

import com.liy.exception.BusinessException;
import com.liy.utils.FileUtils;
import com.liy.utils.UUIDUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

final class StorageKeys {
    private StorageKeys() {}

    static String newKey(String prefix, String directory, MultipartFile file) throws IOException {
        try (InputStream stream = file.getInputStream()) {
            String path = StringUtils.strip(StringUtils.defaultString(prefix), "/");
            String folder = StringUtils.strip(directory, "/");
            String name = UUIDUtils.getUuid() + "." + FileUtils.getExtension(stream);
            return checkedKey((path.isEmpty() ? "" : path + "/") + folder + "/" + name);
        }
    }

    static String url(String base, String key) {
        return StringUtils.stripEnd(base, "/") + "/" + key;
    }

    static String objectKey(String value, String base, String prefix) {
        if (StringUtils.isBlank(value)) {
            throw new BusinessException("文件标识不能为空");
        }
        String key = value;
        String urlPrefix = StringUtils.stripEnd(base, "/") + "/";
        if (StringUtils.isNotBlank(base) && value.startsWith(urlPrefix)) {
            key = value.substring(urlPrefix.length());
        }
        checkedKey(key);
        String folder = StringUtils.strip(StringUtils.defaultString(prefix), "/");
        if (!folder.isEmpty() && !key.startsWith(folder + "/")) {
            throw new BusinessException("文件不属于当前存储目录");
        }
        return key;
    }

    private static String checkedKey(String key) {
        if (key.isBlank() || key.contains("\\") || key.contains(":") || key.contains("%")
                || Arrays.stream(key.split("/", -1)).anyMatch(part -> part.isEmpty() || part.equals(".") || part.equals(".."))) {
            throw new BusinessException("文件路径无效");
        }
        return key;
    }
}
