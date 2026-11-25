package org.example.customerservice.customer.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCustomerRequest(
        @NotBlank(message = "Förnamn måste anges")
        @Size(max = 255, message = "Förnamnet får vara högst 255 tecken")
        String firstName,

        @NotBlank(message = "Efternamn måste anges")
        @Size(max = 255, message = "Efternamnet får vara högst 255 tecken")
        String lastName,

        @NotBlank(message = "E-post måste anges")
        @Email(message = "E-post måste vara giltig")
        @Size(max = 255, message = "E-postadressen får vara högst 255 tecken")
        String email,

        @NotBlank(message = "Telefonnummer måste anges")
        @Size(max = 255, message = "Telefonnumret får vara högst 255 tecken")
        String phoneNumber,

        @NotBlank(message = "Lösenord måste anges")
        String password
) {
    public CreateCustomerRequest {
        if (email != null) {
            email = email.strip();
        }
    }
}
