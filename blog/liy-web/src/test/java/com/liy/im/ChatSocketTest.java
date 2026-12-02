package com.liy.im;

import com.liy.vo.message.ImMessageVO;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.util.concurrent.DefaultEventExecutorGroup;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class ChatSocketTest {
    @Test
    void ticketOpensARealConnectionForCommittedChatMessages() throws Exception {
        SocketTickets tickets = mock(SocketTickets.class);
        when(tickets.consume("local-ticket")).thenReturn("reader");
        NioEventLoopGroup io = new NioEventLoopGroup(1);
        DefaultEventExecutorGroup workers = new DefaultEventExecutorGroup(1);
        Channel server = null;
        WebSocket client = null;
        try {
            server = new ServerBootstrap().group(io).channel(NioServerSocketChannel.class)
                    .childHandler(new WebSocketChanneInitializer(tickets, workers))
                    .bind("127.0.0.1", 0).sync().channel();
            int port = ((InetSocketAddress) server.localAddress()).getPort();
            CompletableFuture<String> received = new CompletableFuture<>();
            client = HttpClient.newHttpClient().newWebSocketBuilder().connectTimeout(Duration.ofSeconds(5))
                    .buildAsync(URI.create("ws://127.0.0.1:" + port + "/webSocket?ticket=local-ticket"),
                            new WebSocket.Listener() {
                                @Override
                                public CompletionStage<?> onText(WebSocket socket, CharSequence data, boolean last) {
                                    received.complete(data.toString());
                                    return null;
                                }
                            }).get(5, TimeUnit.SECONDS);

            ImMessageVO message = new ImMessageVO();
            message.setCode(MessageConstant.PRIVATE_CHAT_CODE);
            message.setFromUserId("sender");
            message.setToUserId("reader");
            message.setContent("hello reader");
            // 在负责握手的同一事件循环投递，确保注册先于发送。
            io.next().submit(() -> new WebSocketInfoService().chat(message)).sync();
            assertThat(received.get(5, TimeUnit.SECONDS)).contains("hello reader");
        } finally {
            if (client != null) client.abort();
            if (server != null) server.close().sync();
            workers.shutdownGracefully(0, 2, TimeUnit.SECONDS).sync();
            io.shutdownGracefully(0, 2, TimeUnit.SECONDS).sync();
        }
    }
}
