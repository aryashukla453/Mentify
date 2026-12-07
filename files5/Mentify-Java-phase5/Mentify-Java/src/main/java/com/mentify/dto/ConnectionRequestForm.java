package com.mentify.dto;

import jakarta.validation.constraints.Size;

/** Optional introduction sent with a mentorship request. The mentor is identified by the URL, the mentee by the login. */
public class ConnectionRequestForm {

    @Size(max = 500, message = "The message must be at most 500 characters")
    private String introMessage;

    public String getIntroMessage() { return introMessage; }
    public void setIntroMessage(String introMessage) { this.introMessage = introMessage; }
}
