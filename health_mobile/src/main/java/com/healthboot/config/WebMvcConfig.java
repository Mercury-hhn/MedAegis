package com.healthboot.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Autowired
    private MemberPageLoginInterceptor memberPageLoginInterceptor;

    @Autowired
    private MemberApiLoginInterceptor memberApiLoginInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(memberPageLoginInterceptor)
                .addPathPatterns("/pages/**")
                .excludePathPatterns(
                        "/pages/login.html",
                        "/pages/health-information.html",
                        "/pages/health-informationDetail.html"
                );

        registry.addInterceptor(memberApiLoginInterceptor)
                .addPathPatterns(
                        "/ai/**",
                        "/api/ai/**",
                        "/checkitem/**",
                        "/consult/**",
                        "/favorite/**",
                        "/health_report/**",
                        "/intervention_plan/**",
                        "/member/playBackMemberMessage",
                        "/member/logout",
                        "/member/editEmail",
                        "/member/editPhoneNumber",
                        "/member/editPassword",
                        "/member/editMember",
                        "/member/reportStats",
                        "/member_family/**",
                        "/message/**",
                        "/order/**",
                        "/ordersetting/**",
                        "/report_interpretation/**",
                        "/setmeal/findById",
                        "/validateCode/send4Order",
                        "/validateCode/send4EditEmail",
                        "/validateCode/checkValidateCodeForEditEmail",
                        "/validateCode/send4EditPhoneNumber",
                        "/validateCode/checkValidateCodeForEditPhoneNumber"
                );
    }
}
