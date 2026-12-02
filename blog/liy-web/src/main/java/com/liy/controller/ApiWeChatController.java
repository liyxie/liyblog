package com.liy.controller;

import com.liy.common.RedisConstants;
import com.liy.service.ApiUserService;
import com.liy.service.RedisService;
import com.liy.utils.RandomUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.chanjar.weixin.common.api.WxConsts;
import me.chanjar.weixin.mp.api.WxMpService;
import me.chanjar.weixin.mp.bean.message.WxMpXmlMessage;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.StringUtils;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.SAXException;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringWriter;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * @author blue
 * @date 2022/1/11
 * @apiNote
 */
@Slf4j
@Tag(name = "微信接口相关控制器")
@RestController()
@RequestMapping("/wechat")
@RequiredArgsConstructor
public class ApiWeChatController {

    private final RedisService redisService;

    private final WxMpService wxMpService;

    private final ApiUserService userService;
    private final Pattern pattern = Pattern.compile("(?i)^DL\\d{4}$");

    @Operation(description = "微信公众号服务器配置校验token", summary = "微信公众号服务器配置校验token")
    @GetMapping(produces = "text/plain;charset=utf-8")
    public String checkSignature(@RequestParam(name = "signature") String signature,
                                 @RequestParam(name = "timestamp") String timestamp,
                                 @RequestParam(name = "nonce") String nonce,
                                 @RequestParam(name = "echostr") String echostr) {
        if (validSignature(timestamp, nonce, signature)) {
            return echostr;
        }
        return "Invalid signature";
    }

    private boolean validSignature(String timestamp, String nonce, String signature) {
        return StringUtils.isNoneBlank(timestamp, nonce, signature, wxMpService.getWxMpConfigStorage().getToken())
                && wxMpService.checkSignature(timestamp, nonce, signature);
    }

    @PostMapping(produces = "application/xml; charset=UTF-8")
    @Operation(description = "处理微信消息", summary = "处理微信消息")
    public String handleMsg(HttpServletRequest request, HttpServletResponse response) {
        if (!validSignature(request.getParameter("timestamp"), request.getParameter("nonce"), request.getParameter("signature"))) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            return "";
        }

        try {
            WxMpXmlMessage message = readMessage(request.getInputStream());
            if (!WxConsts.XmlMsgType.TEXT.equals(message.getMsgType())) {
                return "";
            }
            String content = message.getContent();
            String reply;
            if ("验证码".equals(content)) {
                String code = RandomUtil.generationNumberChar(6);
                redisService.setCacheObject(RedisConstants.WECHAT_CODE + code, code, 30, TimeUnit.MINUTES);
                reply = "您的本次验证码:" + code + ",该验证码30分钟内有效。";
            } else if (pattern.matcher(content).matches()) {
                reply = userService.wechatLogin(message);
            } else {
                reply = "验证不正确或已过期";
            }
            return textReply(reply, message);
        } catch (SAXException | IOException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return "";
        } catch (ParserConfigurationException | XMLStreamException e) {
            throw new IllegalStateException("无法处理公众号消息 XML", e);
        }
    }

    private static WxMpXmlMessage readMessage(InputStream input)
            throws ParserConfigurationException, IOException, SAXException {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newDefaultInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        Element root = factory.newDocumentBuilder().parse(input).getDocumentElement();
        if (!"xml".equals(root.getTagName())) {
            throw new SAXException("无效的消息根节点");
        }
        WxMpXmlMessage message = new WxMpXmlMessage();
        message.setContent("");
        for (Node node = root.getFirstChild(); node != null; node = node.getNextSibling()) {
            switch (node.getNodeName()) {
                case "MsgType" -> message.setMsgType(node.getTextContent());
                case "Content" -> message.setContent(node.getTextContent());
                case "FromUserName" -> message.setFromUser(node.getTextContent());
                case "ToUserName" -> message.setToUser(node.getTextContent());
            }
        }
        if (StringUtils.isAnyBlank(message.getMsgType(), message.getFromUser(), message.getToUser())) {
            throw new SAXException("消息缺少必要字段");
        }
        return message;
    }

    private static String textReply(String content, WxMpXmlMessage message) throws XMLStreamException {
        StringWriter result = new StringWriter();
        XMLStreamWriter writer = XMLOutputFactory.newDefaultFactory().createXMLStreamWriter(result);
        writer.writeStartElement("xml");
        writeElement(writer, "ToUserName", message.getFromUser());
        writeElement(writer, "FromUserName", message.getToUser());
        writeElement(writer, "CreateTime", String.valueOf(Instant.now().getEpochSecond()));
        writeElement(writer, "MsgType", WxConsts.XmlMsgType.TEXT);
        writeElement(writer, "Content", content);
        writer.writeEndElement();
        writer.close();
        return result.toString();
    }

    private static void writeElement(XMLStreamWriter writer, String name, String value) throws XMLStreamException {
        writer.writeStartElement(name);
        writer.writeCharacters(value);
        writer.writeEndElement();
    }
}
