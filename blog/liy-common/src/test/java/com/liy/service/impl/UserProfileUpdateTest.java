package com.liy.service.impl;

import com.liy.dto.user.SystemUserDTO;
import com.liy.entity.User;
import com.liy.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import com.liy.config.FileConfig;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class UserProfileUpdateTest {
    private final UserMapper mapper = mock(UserMapper.class);
    private final UserServiceImpl service = new UserServiceImpl(null, null, mock(FileConfig.class));

    UserProfileUpdateTest() {
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
    }

    @Test
    void profileUpdateDoesNotChangePasswordOrLoginMetadata() {
        service.updateUser(User.builder().id("one").nickname("new name")
                .password("old form value").ipAddress("unexpected").build());

        var patch = ArgumentCaptor.forClass(User.class);
        verify(mapper).updateById(patch.capture());
        assertThat(patch.getValue().getId()).isEqualTo("one");
        assertThat(patch.getValue().getNickname()).isEqualTo("new name");
        assertThat(patch.getValue().getPassword()).isNull();
        assertThat(patch.getValue().getIpAddress()).isNull();
    }

    @Test
    void createResponseOmitsStoredPassword() {
        SystemUserDTO input = new SystemUserDTO();
        input.setUsername("one");
        input.setPassword("local-test-password");
        User created = (User) service.addUser(input).getData();
        assertThat(created.getUsername()).isEqualTo("one");
        assertThat(created.getPassword()).isNull();
    }
}
