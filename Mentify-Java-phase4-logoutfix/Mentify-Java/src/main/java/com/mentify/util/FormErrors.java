package com.mentify.util;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.validation.BindingResult;

/** Turns a BindingResult into a simple field -> message map that JSP pages can read as ${errors['field']}. */
public final class FormErrors {

    private FormErrors() {
    }

    public static Map<String, String> from(BindingResult binding) {
        Map<String, String> errors = new LinkedHashMap<>();
        binding.getFieldErrors().forEach(f ->
                errors.putIfAbsent(f.getField(), f.isBindingFailure() ? "Invalid value" : f.getDefaultMessage()));
        return errors;
    }
}
