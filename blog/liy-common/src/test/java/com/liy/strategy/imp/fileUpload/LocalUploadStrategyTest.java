package com.liy.strategy.imp.fileUpload;

import com.liy.config.FileConfig;
import com.liy.entity.SystemFileConfig;
import com.liy.enums.file.FileUpdateModelEnum;
import com.liy.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class LocalUploadStrategyTest {
    @Test
    void createsDirectoriesAndDeletesByReturnedUrl(@TempDir Path temporary) throws Exception {
        Path root = temporary.resolve("uploads");
        SystemFileConfig local = new SystemFileConfig();
        local.setUrl("https://media.example/img/");
        FileConfig settings = mock(FileConfig.class);
        when(settings.getFileConfigByEnum(FileUpdateModelEnum.LOCAL)).thenReturn(local);
        when(settings.getLocalUploadRoot()).thenReturn(root);
        LocalUploadStrategyImpl store = new LocalUploadStrategyImpl(settings);
        byte[] bytes = Base64.getDecoder().decode("R0lGODlhAQABAIABAP///wAAACwAAAAAAQABAAACAkQBADs=");
        String url = store.fileUpload(new MockMultipartFile("file", "pixel.gif", "image/gif", bytes), "common/");
        assertThat(url).startsWith(local.getUrl() + "common/").endsWith(".gif");
        Path saved = root.resolve(url.substring(local.getUrl().length()));
        assertThat(Files.readAllBytes(saved)).isEqualTo(bytes);
        assertThat(store.deleteFile(url)).isTrue();
        assertThat(saved).doesNotExist();
        assertThat(store.deleteFile(url)).isTrue();
    }

    @Test
    void resolvesCloudUrlsAndRelativeKeysWithinTheConfiguredPrefix() {
        String base = "https://media.example/";
        assertThat(StorageKeys.objectKey("https://media.example/blog/common/a.gif", base, "/blog/"))
                .isEqualTo("blog/common/a.gif");
        assertThat(StorageKeys.objectKey("blog/common/a.gif", base, "blog")).isEqualTo("blog/common/a.gif");
        assertThatThrownBy(() -> StorageKeys.objectKey("another/common/a.gif", base, "blog"))
                .isInstanceOf(BusinessException.class);
    }
}
