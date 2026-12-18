package com.example.shop.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.shop.entity.BehaviorLog;
import com.example.shop.mapper.BehaviorLogMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;

/** 行为日志服务：记录浏览/加购/购买/登录等操作，供管理端审计 */
@Service
@RequiredArgsConstructor
public class LogService {
    private final BehaviorLogMapper logMapper;

    public void record(Long userId, String username, String module, String action, String detail) {
        BehaviorLog log = new BehaviorLog();
        log.setUserId(userId);
        log.setUsername(username);
        log.setModule(module);
        log.setAction(action);
        log.setDetail(detail);
        log.setIp(currentIp());
        logMapper.insert(log);
    }

    public List<BehaviorLog> listLatest(int limit) {
        LambdaQueryWrapper<BehaviorLog> qw = new LambdaQueryWrapper<>();
        qw.orderByDesc(BehaviorLog::getId).last("LIMIT " + limit);
        return logMapper.selectList(qw);
    }

    private String currentIp() {
        try {
            HttpServletRequest req = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
            String ip = req.getHeader("X-Forwarded-For");
            return (ip == null || ip.isBlank()) ? req.getRemoteAddr() : ip.split(",")[0].trim();
        } catch (Exception e) {
            return "unknown";
        }
    }
}
