package com.example.wechat.controller.request;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class BluecardHeartbeatArea {

    @NotBlank
    @Size(max = 128)
    @Pattern(regexp = "^[^\\p{Cntrl}]+$")
    private String areaName;

    @NotNull
    @Min(0)
    @Max(1_000_000)
    private Integer spaceCount;

    @NotNull
    @Min(0)
    @Max(1_000_000)
    private Integer lastSpaceCount;

    @NotNull
    @Min(0)
    @Max(1_000_000)
    private Integer bookSpaceCount;

    @NotNull
    @Min(0)
    @Max(1_000_000)
    private Integer bookInParkCount;

    @NotNull
    @Min(0)
    @Max(Integer.MAX_VALUE)
    private Integer areaId;

    @JsonAnySetter
    public void rejectUnknownField(String field, Object ignored) {
        throw new IllegalArgumentException("未知区域字段: " + field);
    }
}
