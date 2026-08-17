package com.example.wechat.controller.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserInfoVO {
    private String id;
    private String userName;
    private String realName;
    private String companyId;
    private String departmentId;
    private String companyName;
    private String departmentName;
    private String role;
    //normal  manage
    private String permission;
    private String roleName;
    //normal  manage
    private String permissionName;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updatedAt;
}
