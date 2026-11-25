package org.example.customerservice.customer.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "E-post måste anges")
        @Email(message = "E-post måste vara giltig")
        @Size(max = 255, message = "E-postadressen får vara högst 255 tecken")
        String email,

        @NotBlank(message = "Lösenord måste anges")
        String password
) {
    public LoginRequest {
        if (email != null) {
            email = email.strip();
        }
    }
}
