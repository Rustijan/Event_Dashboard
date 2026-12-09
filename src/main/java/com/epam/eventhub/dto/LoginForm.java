package com.epam.eventhub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public class LoginForm {


    @NotBlank(message = "Email is required")
    @Email(message = "Please enter a valid email")
    private String email;

    @NotBlank(message = "Password is required")
    private String password;
    public LoginForm(String email, String password){
        this.email = email;
        this.password = password;
    }
    public LoginForm(){}


    public String getEmail() {
        return email;
    }
    public void setEmail(String email) {
        // Trim before @Email validation so "  user@example.com " is accepted.
        this.email = email == null ? null : email.trim();
    }
    public String getPassword() {
        return password;
    }
    public void setPassword(String password) {
        this.password = password;
    }

}
