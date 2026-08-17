package com.example.wechat.controller.request;

import lombok.Data;

@Data
public class AccountPermissionParam {
    private String userName;
    private String realName;
    private String password;
    private String role;
    private Boolean enabled;
}
