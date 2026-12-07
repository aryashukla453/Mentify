package com.mentify.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;

/**
 * Error handling for JSP page controllers: business exceptions are rendered through error.jsp
 * with the right HTTP status. Other errors fall through to Spring Boot's /error mapping,
 * which also renders error.jsp. REST controllers are handled earlier by ApiExceptionHandler.
 */
@ControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
public class WebExceptionHandler {

    @ExceptionHandler(MentifyException.class)
    public ModelAndView handleMentify(MentifyException ex, HttpServletRequest request) {
        ModelAndView mav = new ModelAndView("error");
        mav.setStatus(ex.getStatus());
        mav.addObject("status", ex.getStatus().value());
        mav.addObject("error", ex.getStatus().getReasonPhrase());
        mav.addObject("message", ex.getMessage());
        mav.addObject("path", request.getRequestURI());
        return mav;
    }
}
