package com.healthboot.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.builders.WebSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;


@Configuration
@EnableWebSecurity
@EnableGlobalMethodSecurity(prePostEnabled = true)
public class SecurityConfig extends WebSecurityConfigurerAdapter {

    @Autowired
    private UserDetailsService userService;

    @Lazy
    @Autowired
    private BCryptPasswordEncoder passwordEncoder;


    @Override
    protected void configure(AuthenticationManagerBuilder auth) throws Exception {
        auth.userDetailsService(userService).passwordEncoder(passwordEncoder);
    }


    @Override
    protected void configure(HttpSecurity http) throws Exception {

        //禁用跨域保护
        http.csrf().disable();

        //授权规则：静态资源/登录页/Actuator监控抓取端点放行，其余请求需登录
        http.authorizeRequests()
                .antMatchers("/login.html", "/login.do",
                        "/actuator/health", "/actuator/info", "/actuator/prometheus",
                        "/css/**", "/img/**", "/images/**", "/js/**", "/plugins/**", "/ftl/**", "/1551961057/**")
                .permitAll()
                .anyRequest().authenticated();

        //配置自定义登录页
        http.formLogin()
                .loginPage("/login.html")
                .usernameParameter("username")
                .passwordParameter("password")
                .loginProcessingUrl("/login.do")
                .defaultSuccessUrl("/pages/main.html")
                .failureForwardUrl("/login.html");

        //配置登出
        http.logout()
                .logoutUrl("/logout.do")
                .logoutSuccessUrl("/login.html")
                .invalidateHttpSession(true);

        // 后台主框架通过同源 iframe 承载业务页，不能使用默认 DENY。
        http.headers().frameOptions().sameOrigin();

        http.exceptionHandling().accessDeniedPage("/login.html");

    }

    @Override
    public void configure(WebSecurity webSecurity) throws Exception {
        //忽略静态资源
        webSecurity.ignoring().antMatchers("/css/**", "/img/**", "/images/**", "/js/**", "/plugins/**", "/ftl/**", "/1551961057/**");
    }

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }


}
