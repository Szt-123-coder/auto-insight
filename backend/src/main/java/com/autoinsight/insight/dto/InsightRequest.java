package com.autoinsight.insight.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record InsightRequest(
        @NotBlank(message = "问题不能为空")
        @Size(max = 300, message = "问题不能超过 300 字")
        String question) {
}
