package com.tpjy.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.annotation.Resource;
import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Resource
    private LoginInterceptor loginInterceptor;
    @Resource
    private AppProps props;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(loginInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns("/login", "/logout", "/css/**", "/js/**", "/fonts/**",
                        "/echarts/**", "/bootstrap/**", "/error");
    }

    /** 视频、抽帧和曲线目录分开映射，便携版数据目录变化后仍可回放。 */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/upload/video/**")
                .addResourceLocations(toResourceLocation(props.getVideoDir()));
        registry.addResourceHandler("/upload/frame/**")
                .addResourceLocations(toResourceLocation(props.getFrameDir()));
        registry.addResourceHandler("/upload/curve/**")
                .addResourceLocations(toResourceLocation(
                        Paths.get(System.getProperty("user.dir"), "upload", "curve").toString()));
    }

    private String toResourceLocation(String directory) {
        Path path = Paths.get(directory).toAbsolutePath().normalize();
        String uri = path.toUri().toString();
        return uri.endsWith("/") ? uri : uri + "/";
    }
}
