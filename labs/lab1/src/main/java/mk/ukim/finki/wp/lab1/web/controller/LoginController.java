package mk.ukim.finki.wp.lab1.web.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
public class LoginController {

    // Only shows the page; Spring Security itself handles POST /login
    @GetMapping("/login")
    public String getLoginPage() {
        return "login";
    }

    // @RequestMapping (not @GetMapping): a denied POST is forwarded here as a POST
    @RequestMapping("/access-denied")
    public String getAccessDeniedPage() {
        return "access-denied";
    }
}
