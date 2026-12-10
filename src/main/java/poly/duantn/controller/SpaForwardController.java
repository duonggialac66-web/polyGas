package poly.duantn.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controller điều hướng SPA (Single Page Application Forwarding)
 * Cho phép người dùng truy cập trực tiếp các đường dẫn trình duyệt như /dashboard, /orders
 * mà không bị lỗi 404 Whitelabel Error của Spring Boot.
 */
@Controller
public class SpaForwardController {

    @GetMapping(value = {
            "/dashboard",
            "/orders",
            "/customers",
            "/inventory",
            "/expenses",
            "/salary",
            "/users",
            "/settings"
    })
    public String forwardSpaRoutes() {
        return "forward:/index.html";
    }
}

