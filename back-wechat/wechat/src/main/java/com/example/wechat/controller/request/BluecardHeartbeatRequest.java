package com.example.wechat.controller.request;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class BluecardHeartbeatRequest {

    @NotBlank
    @Pattern(regexp = "^[A-Za-z0-9_-]{1,64}$")
    private String parkNumber;

    @NotBlank
    @Size(max = 128)
    @Pattern(regexp = "^[^\\p{Cntrl}]+$")
    private String parkName;

    @NotNull
    @Min(0)
    @Max(1_000_000)
    private Integer spaceCount;

    @NotNull
    @Min(0)
    @Max(1_000_000)
    private Integer freeSpaceCount;

    @NotNull
    @Min(0)
    @Max(1_000_000)
    private Integer bookSpaceCount;

    @NotNull
    @Min(0)
    @Max(1_000_000)
    private Integer bookInParkCount;

    @NotNull
    @Size(max = 100)
    private List<@Valid BluecardHeartbeatArea> areaList;

    @JsonAnySetter
    public void rejectUnknownField(String field, Object ignored) {
        throw new IllegalArgumentException("未知请求字段: " + field);
    }
}
