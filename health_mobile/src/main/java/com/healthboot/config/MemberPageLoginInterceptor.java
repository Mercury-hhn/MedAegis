package com.healthboot.config;

import com.healthboot.pojo.Member;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@Component
public class MemberPageLoginInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        Object currentMember = request.getSession().getAttribute("MemberMessage");
        if (currentMember instanceof Member) {
            return true;
        }
        response.sendRedirect("/pages/login.html");
        return false;
    }
}
