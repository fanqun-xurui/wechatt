package com.example.wechat.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "bluecard")
public class BluecardIntegrationProperties {

    /** 蓝卡分配的太仓站场库编号；未配置时接口关闭。 */
    private String parkNumber = "";

    /** 蓝卡分配的签名密钥；只允许通过环境变量注入。 */
    private String signKey = "";

    /** 逗号分隔的可信源 IP 或 CIDR；默认要求配置后才开放接口。 */
    private String allowedRemoteAddresses = "";

    /**
     * 逗号分隔的可信反向代理 IP 或 CIDR。只有直连来源命中此列表时，
     * 才允许使用代理生成的 X-Forwarded-Proto 判断外部请求是否为 HTTPS。
     */
    private String trustedProxyAddresses = "";

    private boolean requireIpAllowlist = true;
    private boolean requireHttps = true;
    private int maxRequestBytes = 65_536;
    private int ingressRateLimitPerMinute = 30;
    private int parkRateLimitPerMinute = 10;
    private int duplicateSuppressionSeconds = 5;
    private long staleSeconds = 90;

    public boolean isSignatureConfigured() {
        return parkNumber != null && !parkNumber.isBlank()
                && signKey != null && !signKey.isBlank();
    }

    public boolean isIpAllowlistConfigured() {
        return !requireIpAllowlist
                || (allowedRemoteAddresses != null && !allowedRemoteAddresses.isBlank());
    }

    public boolean isEndpointConfigured() {
        return isSignatureConfigured() && isIpAllowlistConfigured();
    }
}
