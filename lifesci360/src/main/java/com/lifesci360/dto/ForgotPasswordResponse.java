package com.lifesci360.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Response from the forgot password initiation. In development mode, the OTP is included in the response body.")
public class ForgotPasswordResponse {

    @Schema(description = "Status message indicating the result of the request", example = "OTP sent to scientist.one@lifesci360.com")
    private String message;

    @Schema(description = "[DEV MODE ONLY] OTP value — included in response only when dev.mode.enabled=true in application properties", example = "482917")
    private String otp;
}
