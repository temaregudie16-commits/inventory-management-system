
package com.university.inventory.shared.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TokenRefreshResponseDTO implements Serializable {

    private String accessToken;
    private String tokenType = "Bearer";
    private long expiresIn;
}
