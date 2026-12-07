package com.mentify.util;

import com.mentify.exception.MentifyException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Runs a service call from a POST-redirect-GET page action and turns the outcome into a flash message. */
public final class FlashActions {

    private FlashActions() {
    }

    /** Always returns "redirect:" + target. A business error (MentifyException) becomes an error flash message. */
    public static String run(RedirectAttributes redirect, Runnable action, String successMessage, String target) {
        try {
            action.run();
            redirect.addFlashAttribute("successMessage", successMessage);
        } catch (MentifyException ex) {
            redirect.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:" + target;
    }
}
