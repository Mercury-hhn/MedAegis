package com.healthboot.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;


@Controller
@RequestMapping("/")
public class MyController {
    @RequestMapping
    public String login() {
        return "redirect:/pages/login.html";
    }

    @RequestMapping("/login")
    public String loginRoute() {
        return "redirect:/pages/login.html";
    }

    @RequestMapping("/login.html")
    public String loginHtmlRoute() {
        return "redirect:/pages/login.html";
    }
}
