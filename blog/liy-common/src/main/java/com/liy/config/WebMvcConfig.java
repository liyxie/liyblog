package com.liy.config;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.router.SaRouter;
import com.liy.common.Constants;
import com.liy.common.ResultCode;
import com.liy.exception.BusinessException;
import com.liy.mapper.UserMapper;
import com.liy.config.intercept.PageableInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.resource.PathResourceResolver;
import java.io.IOException;
import java.nio.file.Path;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.*;

/**
 * @author blue
 * @date 2022/3/10
 * @apiNote
 */
@Configuration
@EnableWebMvc
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer  {
    private final UserMapper userMapper;


    private final FileConfig fileConfig;


    /**
     * 注册sa-token的拦截器，打开注解式鉴权功能 (如果您不需要此功能，可以删除此类)
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        //分页拦截器
        registry.addInterceptor(new PageableInterceptor());

        // 注册Sa-Token的路由拦截器
        registry.addInterceptor(new SaInterceptor(handler ->
                SaRouter.match("/system/**").notMatch("/system/file/upload").check(route -> {
                    String userId = StpUtil.getLoginIdAsString();
                    if (!StpUtil.hasRole(Constants.ADMIN_CODE) && userMapper.getMenuId(userId).isEmpty()) {
                        throw new BusinessException(ResultCode.NO_PERMISSION);
                    }
                })))
                .addPathPatterns("/**");

    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {

        registry.addResourceHandler("/webjars/**").addResourceLocations(
                    "classpath:/META-INF/resources/webjars/");
        registry.addResourceHandler("doc.html").addResourceLocations("classpath:/META-INF/resources/");
        registry.addResourceHandler("/img/**")
                .addResourceLocations(new FileSystemResource(fileConfig.getLocalUploadRoot().toString() + "/"))
                .resourceChain(false).addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String path, Resource location) throws IOException {
                        Path root = fileConfig.getLocalUploadRoot();
                        Resource file = super.getResource(path, new FileSystemResource(root.toString() + "/"));
                        return file != null && file.getFile().toPath().toRealPath().startsWith(root.toRealPath())
                                ? file : null;
                    }
                });
    }

    /**
     * 注册跨域信息
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins("*") // 允许所有跨域地址
                .allowedHeaders("*")
                .allowedMethods("*")
                .maxAge(3600);
    }

}
