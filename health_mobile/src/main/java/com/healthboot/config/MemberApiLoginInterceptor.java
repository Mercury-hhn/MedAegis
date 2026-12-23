package com.healthboot.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.healthboot.entity.Result;
import com.healthboot.pojo.Member;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;

@Component
public class MemberApiLoginInterceptor implements HandlerInterceptor {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        Object currentMember = request.getSession().getAttribute("MemberMessage");
        if (currentMember instanceof Member) {
            return true;
        }

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json;charset=UTF-8");
        Result result = new Result(false, "未登录或登录已过期，请重新登录");
        response.getWriter().write(OBJECT_MAPPER.writeValueAsString(result));
        return false;
    }
}
