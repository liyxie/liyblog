package com.liy.mapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.liy.config.FileConfig;
import com.liy.dto.system.UpdateSystemConfigDTO;
import com.liy.entity.SystemConfig;
import com.liy.entity.SystemFileConfig;
import com.liy.vo.system.SystemFileConfigVO;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StorageSettingsTest {
    @Test
    void resolvesRelativeKeysWithTheMatchingProviderAndKeepsExternalUrls() {
        SystemFileConfig local = new SystemFileConfig();
        local.setId(1);
        local.setUrl("https://media.example/");
        local.setTypeName("local");
        SystemFileConfig cloud = new SystemFileConfig();
        cloud.setId(2);
        cloud.setUrl("https://media.example/bucket/");
        cloud.setTypeName("cloud");
        SystemConfig site = new SystemConfig();
        site.setFileUploadWay(2);
        var providers = mock(SystemFileConfigMapper.class);
        var sites = mock(SystemConfigMapper.class);
        when(providers.selectList(null)).thenReturn(List.of(local, cloud));
        when(sites.selectOne(null)).thenReturn(site);
        FileConfig settings = new FileConfig(providers, sites);
        settings.init();

        String key = "common/image.gif";
        String url = settings.buildUrl(key);
        assertThat(url).isEqualTo("https://media.example/bucket/" + key);
        assertThat(settings.stripDomain(url)).isEqualTo(key);
        assertThat(settings.buildUrlByTypeName("local", key)).isEqualTo("https://media.example/" + key);
        assertThat(settings.buildUrl("https://external.example/image")).isEqualTo("https://external.example/image");
    }

    @Test
    void acceptsReplacementCredentialsButNeverSerializesThem() throws Exception {
        ObjectMapper json = new ObjectMapper();
        SystemFileConfigVO input = json.readValue("{\"id\":1,\"accessKey\":\"replace-id\",\"secretKey\":\"replace-key\"}", SystemFileConfigVO.class);
        SystemFileConfig settings = SystemFileConfig.voToPo(input);
        assertThat(settings.getSecretKey()).isEqualTo("replace-key");
        assertThat(settings.getAccessKey()).isEqualTo("replace-id");
        assertThat(json.writeValueAsString(input)).doesNotContain("accessKey", "secretKey", "replace-key", "replace-id");
        assertThat(json.writeValueAsString(SystemFileConfigVO.poToVo(settings))).doesNotContain("accessKey", "secretKey");
    }

    @Test
    void blankCloudAndMailCredentialsLeaveTheDatabaseColumnsUntouched() throws Exception {
        Configuration configuration = new Configuration();
        String resource = "mapper/SystemFileConfigMapper.xml";
        try (InputStream input = Resources.getResourceAsStream(resource)) {
            new XMLMapperBuilder(input, configuration, resource, configuration.getSqlFragments()).parse();
        }
        var statement = configuration.getMappedStatement(SystemFileConfigMapper.class.getName() + ".updateSettings");
        SystemFileConfigVO submission = new SystemFileConfigVO();
        submission.setId(1);
        submission.setAccessKey(" ");
        submission.setSecretKey("");
        assertThat(statement.getBoundSql(SystemFileConfig.voToPo(submission)).getSql())
                .doesNotContain("access_key", "secret_key");
        submission.setAccessKey("new-id");
        submission.setSecretKey("new-key");
        assertThat(statement.getBoundSql(SystemFileConfig.voToPo(submission)).getSql())
                .contains("access_key = ?", "secret_key = ?");

        UpdateSystemConfigDTO mail = new UpdateSystemConfigDTO();
        mail.setEmailPassword(" ");
        assertThat(SystemConfig.DtoToPo(mail).getEmailPassword()).isNull();
        mail.setEmailPassword("replacement");
        assertThat(SystemConfig.DtoToPo(mail).getEmailPassword()).isEqualTo("replacement");
    }
}
