package com.example.wechat.entity;


import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.Collection;

@Getter
public class JWTUser extends User {

    private static final long serialVersionUID = 570L;

    private final String role;
    private final String userId;
    private final String realName;

    public JWTUser(String username, String userId, String realName,
                   String role, Collection<? extends GrantedAuthority> authorities) {
        // Spring Security 要求 password 非空；认证上下文只保留固定占位值。
        super(username, "{noop}N/A", authorities);
        this.userId = userId;
        this.realName = realName;
        this.role = role;
    }


}
