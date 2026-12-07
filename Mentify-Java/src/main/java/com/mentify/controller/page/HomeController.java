package com.mentify.controller.page;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Public landing page. Contains no business logic - it only selects the JSP view. */
@Controller
public class HomeController {

    @GetMapping({"/", "/home"})
    public String home() {
        return "public/landing";
    }
}
