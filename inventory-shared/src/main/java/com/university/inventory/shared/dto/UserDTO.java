
package com.university.inventory.shared.dto;

import com.university.inventory.shared.enumtype.UserRole;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.experimental.SuperBuilder;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class UserDTO extends BaseDTO {

    @NotBlank(message = "Username is required")
    @Size(
            min = 3,
            max = 50,
            message = "Username must be between 3 and 50 characters"
    )
    private String username;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    @Size(
            max = 100,
            message = "Email must not exceed 100 characters"
    )
    private String email;

    @Size(
            max = 100,
            message = "Full name must not exceed 100 characters"
    )
    private String fullName;

    private String phoneNumber;

    @Builder.Default
    @NotNull(message = "Role is required")
    private UserRole role = UserRole.VIEWER;

    @Builder.Default
    private Boolean isActive = true;

    @Builder.Default
    private Boolean isLocked = false;

    @Builder.Default
    private Integer failedLoginAttempts = 0;

    // Sensitive fields: do not expose these in API responses.
    private String password;

    private String confirmPassword;
}
