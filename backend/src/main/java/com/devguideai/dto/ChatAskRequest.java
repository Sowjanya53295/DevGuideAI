package com.devguideai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ChatAskRequest(

        @NotBlank(message = "Question cannot be empty.")
        @Size(max = 2000, message = "Question cannot exceed 2000 characters.")
        String question,

        @Pattern(
                regexp = "(?i)^(TECHNOLOGY|EDUCATION|CAREER|BUSINESS_HR|GENERAL)?$",
                message = "Invalid domain."
        )
        String domain

) {
}