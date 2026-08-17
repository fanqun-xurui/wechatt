package com.example.wechat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.wechat.entity.OperationLog;
import com.example.wechat.mapper.OperationLogMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

@Service
public class OperationLogService {

    private final OperationLogMapper mapper;

    public OperationLogService(OperationLogMapper mapper) {
        this.mapper = mapper;
    }

    public void record(String userId, String userName, String realName, String action, String moduleName, String requestPath) {
        OperationLog log = new OperationLog();
        log.setOperatorId(userId);
        log.setUserName(userName);
        log.setRealName(realName);
        log.setAction(action);
        log.setModuleName(moduleName);
        log.setRequestPath(requestPath);
        log.setOperationTime(LocalDateTime.now());
        mapper.insert(log);
    }

    public IPage<OperationLog> page(int pageNum, int pageSize, LocalDateTime startTime, LocalDateTime endTime, String keyword) {
        LambdaQueryWrapper<OperationLog> query = new LambdaQueryWrapper<OperationLog>()
                .ge(startTime != null, OperationLog::getOperationTime, startTime)
                .le(endTime != null, OperationLog::getOperationTime, endTime)
                .and(StringUtils.hasText(keyword), wrapper -> wrapper
                        .like(OperationLog::getUserName, keyword)
                        .or().like(OperationLog::getRealName, keyword)
                        .or().like(OperationLog::getAction, keyword)
                        .or().like(OperationLog::getModuleName, keyword))
                .orderByDesc(OperationLog::getOperationTime);
        return mapper.selectPage(new Page<>(Math.max(pageNum, 1), Math.min(Math.max(pageSize, 1), 100)), query);
    }

    @Scheduled(cron = "0 30 3 * * *")
    public void removeExpiredRecords() {
        mapper.delete(new LambdaQueryWrapper<OperationLog>()
                .lt(OperationLog::getOperationTime, LocalDateTime.now().minusMonths(3)));
    }
}
