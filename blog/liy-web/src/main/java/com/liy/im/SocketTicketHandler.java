package com.liy.im;

import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.*;
import lombok.RequiredArgsConstructor;

import java.util.List;

@RequiredArgsConstructor
final class SocketTicketHandler extends SimpleChannelInboundHandler<FullHttpRequest> {
    private final SocketTickets tickets;

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, FullHttpRequest request) {
        List<String> values = new QueryStringDecoder(request.uri()).parameters().get("ticket");
        String userId = values != null && values.size() == 1 ? tickets.consume(values.get(0)) : null;
        if (userId == null || NettyAttrUtil.getUserId(ctx.channel()) != null) {
            ctx.writeAndFlush(new DefaultFullHttpResponse(HttpVersion.HTTP_1_1, HttpResponseStatus.UNAUTHORIZED))
                    .addListener(ChannelFutureListener.CLOSE);
            return;
        }
        NettyAttrUtil.setUserId(ctx.channel(), userId);
        ctx.fireChannelRead(request.retain());
    }
}
