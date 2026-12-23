package com.healthboot.controller;

import com.aliyuncs.http.HttpResponse;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletResponse;
import java.io.*;


@Controller
@RequestMapping("/")
public class MyController {
    @RequestMapping
    public String login() {
        return "redirect:/login.html";
    }

    @PostMapping("/redirect")
    public String redirect(String linkUrl) {
        String url = "redirect:/pages/" + linkUrl;
        return url;
    }
}
