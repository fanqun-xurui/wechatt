package com.example.wechat.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledOnOs(OS.WINDOWS)
@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class BluecardHeartbeatScriptIntegrationTest {

    private static final String PARK_NUMBER = "p170818090938";
    private static final String SIGN_KEY = "vendor-secret-key";

    @LocalServerPort
    private int port;

    @Test
    void powershellScriptPostsValidHeartbeat() throws Exception {
        ProcessResult result = runScript("success");

        assertEquals(0, result.exitCode(), result.output());
        assertTrue(result.output().contains("PASS: the signed request was accepted."), result.output());
    }

    @Test
    void powershellScriptConfirmsInvalidSignatureIsRejected() throws Exception {
        ProcessResult result = runScript("invalid-signature");

        assertEquals(0, result.exitCode(), result.output());
        assertTrue(result.output().contains("PASS: the invalid signature was rejected."), result.output());
    }

    private ProcessResult runScript(String mode) throws Exception {
        Path script = Path.of("scripts", "test-bluecard-heartbeat.ps1").toAbsolutePath();
        assertTrue(Files.isRegularFile(script), "测试脚本不存在: " + script);

        String systemRoot = System.getenv().getOrDefault("SystemRoot", "C:\\Windows");
        Path powershell = Path.of(
                systemRoot, "System32", "WindowsPowerShell", "v1.0", "powershell.exe");
        assertTrue(Files.isRegularFile(powershell), "找不到 Windows PowerShell: " + powershell);

        ProcessBuilder builder = new ProcessBuilder(
                powershell.toString(),
                "-NoProfile",
                "-ExecutionPolicy", "Bypass",
                "-File", script.toString(),
                "-Url", "http://127.0.0.1:" + port
                        + "/api/v1/public/integrations/bluecard/heartbeat",
                "-Mode", mode);
        builder.redirectErrorStream(true);
        builder.environment().put("BLUECARD_PARK_NUMBER", PARK_NUMBER);
        builder.environment().put("BLUECARD_SIGN_KEY", SIGN_KEY);

        Process process = builder.start();
        boolean completed = process.waitFor(Duration.ofSeconds(20).toMillis(), TimeUnit.MILLISECONDS);
        if (!completed) {
            process.destroyForcibly();
            throw new IOException("PowerShell POST 测试在20秒内未完成");
        }
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        return new ProcessResult(process.exitValue(), output);
    }

    private record ProcessResult(int exitCode, String output) {
    }
}
