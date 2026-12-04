package poly.duantn.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controller điều hướng SPA (Single Page Application Forwarding)
 * Cho phép người dùng truy cập trực tiếp các đường dẫn trình duyệt như /employment, /dashboard, /users
 * mà không bị lỗi 404 Whitelabel Error của Spring Boot.
 */
@Controller
public class SpaForwardController {

    @GetMapping(value = {
            "/login",
            "/register",
            "/customer-portal",
            "/employment",
            "/employment/**",
            "/employees",
            "/employees/**",
            "/users",
            "/customers",
            "/debts",
            "/expenses",
            "/admin/view_report",
            "/admin/view-report",
            "/dashboard",
            "/inventory",
            "/debt-reports",
            "/salary",
            "/settings"
    })
    public String forwardSpaRoutes() {
        return "forward:/index.html";
    }
}
