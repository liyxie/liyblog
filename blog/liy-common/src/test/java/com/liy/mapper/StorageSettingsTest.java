package com.liy.mapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.liy.dto.system.UpdateSystemConfigDTO;
import com.liy.entity.SystemConfig;
import com.liy.entity.SystemFileConfig;
import com.liy.vo.system.SystemFileConfigVO;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;

import static org.assertj.core.api.Assertions.assertThat;

class StorageSettingsTest {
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
