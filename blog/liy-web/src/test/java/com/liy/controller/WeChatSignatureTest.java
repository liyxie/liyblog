package com.liy.controller;

import com.liy.service.ApiUserService;
import com.liy.service.RedisService;
import jakarta.servlet.http.HttpServletResponse;
import me.chanjar.weixin.mp.api.WxMpConfigStorage;
import me.chanjar.weixin.mp.api.WxMpService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import org.w3c.dom.Element;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

import static com.liy.common.RedisConstants.WECHAT_CODE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class WeChatSignatureTest {
    private final RedisService redis = mock(RedisService.class);
    private final ApiUserService users = mock(ApiUserService.class);
    private final WxMpService wechat = mock(WxMpService.class);
    private final ApiWeChatController controller = new ApiWeChatController(redis, wechat, users);

    @Test
    void onlyVerifiedOfficialAccountMessagesIssueReadingCodes() throws Exception {
        WxMpConfigStorage config = mock(WxMpConfigStorage.class);
        when(wechat.getWxMpConfigStorage()).thenReturn(config);
        when(config.getToken()).thenReturn("configured-token");
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setContent(("<xml><ToUserName>account</ToUserName><FromUserName><![CDATA[reader&sender]]></FromUserName>"
                + "<MsgType>text</MsgType><Content>验证码</Content></xml>").getBytes(StandardCharsets.UTF_8));
        request.setParameter("timestamp", "timestamp");
        request.setParameter("nonce", "nonce");
        request.setParameter("signature", "signature");
        MockHttpServletResponse response = new MockHttpServletResponse();
        assertThat(controller.handleMsg(request, response)).isEmpty();
        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_FORBIDDEN);
        verifyNoInteractions(redis, users);

        when(wechat.checkSignature("timestamp", "nonce", "signature")).thenReturn(true);
        String reply = controller.handleMsg(request, new MockHttpServletResponse());
        Element xml = DocumentBuilderFactory.newDefaultInstance().newDocumentBuilder()
                .parse(new ByteArrayInputStream(reply.getBytes(StandardCharsets.UTF_8))).getDocumentElement();
        assertThat(xml.getTagName()).isEqualTo("xml");
        assertThat(xml.getElementsByTagName("ToUserName").item(0).getTextContent()).isEqualTo("reader&sender");
        assertThat(xml.getElementsByTagName("FromUserName").item(0).getTextContent()).isEqualTo("account");
        assertThat(xml.getElementsByTagName("Content").item(0).getTextContent()).containsPattern("验证码:[0-9]{6}");

        verify(redis).setCacheObject(startsWith(WECHAT_CODE), matches("[0-9]{6}"), eq(30), eq(TimeUnit.MINUTES));
    }
}
