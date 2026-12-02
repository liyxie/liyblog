package com.liy.im;

import com.alibaba.fastjson.JSONObject;
import com.liy.vo.message.ImMessageVO;
import io.netty.handler.codec.http.websocketx.PingWebSocketFrame;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class WebSocketInfoService {
    public void sendPing() {
        SessionHolder.channelGroup.writeAndFlush(new PingWebSocketFrame());
    }

    public void chat(ImMessageVO message) {
        TextWebSocketFrame frame = new TextWebSocketFrame(JSONObject.toJSONString(message));
        if (message.getCode() == MessageConstant.PRIVATE_CHAT_CODE) {
            SessionHolder.channelGroup.writeAndFlush(frame, channel -> {
                String userId = NettyAttrUtil.getUserId(channel);
                return userId != null && (Objects.equals(userId, message.getFromUserId())
                        || Objects.equals(userId, message.getToUserId()));
            });
        } else {
            SessionHolder.channelGroup.writeAndFlush(frame);
        }
    }
}
