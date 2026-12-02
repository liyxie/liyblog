package com.liy;

import com.liy.im.WebSocketChanneInitializer;
import com.liy.im.WebSocketConstant;
import com.liy.im.SocketTickets;
import io.netty.util.concurrent.DefaultEventExecutorGroup;
import com.liy.im.WebSocketInfoService;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import org.dromara.x.file.storage.spring.EnableFileStorage;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.servlet.ServletComponentScan;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.concurrent.TimeUnit;

/**
 * springboot启动类
 */
@SpringBootApplication
@MapperScan(basePackages = {"com.liy.mapper"})
//@EsMapperScan("com.liy.mapper")
@ServletComponentScan
@EnableAsync
@EnableFileStorage
@EnableScheduling
public class Application {
    public static void main(String[] args) throws UnknownHostException {
        ConfigurableApplicationContext application = SpringApplication.run(Application.class, args);
        Environment env = application.getEnvironment();
        String ip = InetAddress.getLocalHost().getHostAddress();
        String port = env.getProperty("server.port");
        String path = env.getProperty("server.servlet.context-path");
        System.out.println("\n----------------------------------------------------------\n\t" +
                "blog is running! Access URLs:\n\t" +
                "Local: \t\thttp://localhost:" + port + path + "/\n\t" +
                "External: \thttp://" + ip + ":" + port + path + "/\n\t" +
                "Knife4j-ui: \thttp://" + ip + ":" + port + path + "/doc.html\n\t" +
                "----------------------------------------------------------");
        startNettyMsgServer(application.getBean(SocketTickets.class));

    }

    private static void startNettyMsgServer(SocketTickets tickets) {
        // 使用多Reactor多线程模型，EventLoopGroup相当于线程池，内部维护一个或多个线程（EventLoop），每个EventLoop可处理多个Channel（单线程处理多个IO任务）
        // 创建主线程组EventLoopGroup，专门负责建立连接
        EventLoopGroup bossGroup = new NioEventLoopGroup(1);
        // 创建子线程组，专门负责IO任务的处理
        EventLoopGroup workGroup = new NioEventLoopGroup();
        DefaultEventExecutorGroup ticketWorkers = new DefaultEventExecutorGroup(4);
        try {
            ServerBootstrap b = new ServerBootstrap();
            b.group(bossGroup, workGroup);
            b.channel(NioServerSocketChannel.class);
            b.childHandler(new WebSocketChanneInitializer(tickets, ticketWorkers));
            System.out.println("服务端开启等待客户端连接....");
            Channel ch = b.bind(WebSocketConstant.WEB_SOCKET_PORT).sync().channel();

            WebSocketInfoService sessions = new WebSocketInfoService();
            ch.eventLoop().scheduleAtFixedRate(sessions::sendPing, 3, 10, TimeUnit.SECONDS);
            ch.closeFuture().sync();


        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            ticketWorkers.shutdownGracefully();
            bossGroup.shutdownGracefully();
            workGroup.shutdownGracefully();
        }
    }

}
