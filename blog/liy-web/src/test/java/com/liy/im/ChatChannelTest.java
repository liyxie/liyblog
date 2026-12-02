package com.liy.im;

import com.liy.vo.message.ImMessageVO;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.channel.DefaultChannelId;
import io.netty.handler.codec.http.*;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class ChatChannelTest {
    @Test
    void authorizedUpgradeBindsTheTicketOwner() {
        SocketTickets tickets = mock(SocketTickets.class);
        when(tickets.consume("test-ticket")).thenReturn("reader");
        EmbeddedChannel channel = new EmbeddedChannel(new SocketTicketHandler(tickets));
        try {
            FullHttpRequest request = new DefaultFullHttpRequest(HttpVersion.HTTP_1_1,
                    HttpMethod.GET, "/webSocket?ticket=test-ticket");
            assertThat(channel.writeInbound(request)).isTrue();
            assertThat(NettyAttrUtil.getUserId(channel)).isEqualTo("reader");
            ((FullHttpRequest) channel.readInbound()).release();
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    @Test
    void expiredTicketClosesTheConnection() {
        EmbeddedChannel channel = new EmbeddedChannel(new SocketTicketHandler(mock(SocketTickets.class)));
        try {
            channel.writeInbound(new DefaultFullHttpRequest(HttpVersion.HTTP_1_1,
                    HttpMethod.GET, "/webSocket?ticket=expired"));
            FullHttpResponse response = channel.readOutbound();
            assertThat(response.status()).isEqualTo(HttpResponseStatus.UNAUTHORIZED);
            response.release();
            assertThat(channel.isOpen()).isFalse();
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    @Test
    void reconnectingReaderReceivesPrivateMessagesOnlyOnTheirActiveTabs() {
        EmbeddedChannel old = online("reader");
        EmbeddedChannel active = online("reader");
        EmbeddedChannel unrelated = online("other");
        try {
            old.close();
            ImMessageVO message = new ImMessageVO();
            message.setCode(MessageConstant.PRIVATE_CHAT_CODE);
            message.setFromUserId("offline-sender");
            message.setToUserId("reader");
            new WebSocketInfoService().chat(message);
            TextWebSocketFrame frame = active.readOutbound();
            assertThat(frame.text()).contains("offline-sender");
            frame.release();
            assertThat((Object) unrelated.readOutbound()).isNull();
        } finally {
            old.finishAndReleaseAll();
            active.finishAndReleaseAll();
            unrelated.finishAndReleaseAll();
        }
    }

    private EmbeddedChannel online(String user) {
        EmbeddedChannel channel = new EmbeddedChannel(DefaultChannelId.newInstance());
        NettyAttrUtil.setUserId(channel, user);
        SessionHolder.channelGroup.add(channel);
        return channel;
    }
}
