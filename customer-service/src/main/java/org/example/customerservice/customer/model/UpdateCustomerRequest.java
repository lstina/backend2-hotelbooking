package org.example.customerservice.customer.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateCustomerRequest(
        @NotBlank(message = "Förnamn måste anges")
        @Size(max = 255, message = "Förnamnet får vara högst 255 tecken")
        String firstName,

        @NotBlank(message = "Efternamn måste anges")
        @Size(max = 255, message = "Efternamnet får vara högst 255 tecken")
        String lastName,

        @NotBlank(message = "Telefonnummer måste anges")
        @Pattern(regexp = "[0-9()+-]{1,20}", message = "Fyll i giltigt nummer")
        String phoneNumber,

        String currentPassword,
        String newPassword
) {
    public UpdateCustomerRequest {
        if (phoneNumber != null) {
            phoneNumber = phoneNumber.strip();
        }
    }
}
