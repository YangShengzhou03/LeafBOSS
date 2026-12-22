package com.leafboss.controller;

import com.leafboss.common.Result;
import com.leafboss.entity.CardKey;
import com.leafboss.entity.User;
import com.leafboss.service.CardKeyService;
import com.leafboss.service.DashboardService;
import com.leafboss.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class DashboardController {

    @Autowired
    private CardKeyService cardKeyService;

    @Autowired
    private DashboardService dashboardService;

    @Autowired
    private UserService userService;

    @GetMapping("/stats")
    public Result<Map<String, Object>> getDashboardStats() {
        Map<String, Object> stats = dashboardService.getStats(null);

        // 管理员专属指标
        long totalCardKeys = cardKeyService.count();
        long activatedKeys = cardKeyService.lambdaQuery()
                .in(CardKey::getStatus, "已使用", "已吊销").count();
        stats.put("totalCardKeys", (int) totalCardKeys);
        stats.put("activationRate", totalCardKeys > 0 ? Math.round(activatedKeys * 10000.0 / totalCardKeys) / 100.0 : 0.0);
        stats.put("userCount", (int) userService.count());

        LocalDateTime startOfToday = LocalDate.now().atStartOfDay();
        long newUsersToday = userService.lambdaQuery()
                .ge(User::getRegisteredAt, startOfToday)
                .lt(User::getRegisteredAt, startOfToday.plusDays(1))
                .count();
        stats.put("newUsersToday", (int) newUsersToday);

        return Result.success(stats);
    }

    @GetMapping("/daily-revenue-trend")
    public Result<Map<String, Object>> getDailyRevenueTrend(
            @RequestParam(defaultValue = "30") int days) {
        return Result.success(dashboardService.getDailyRevenueTrend(days, null));
    }

    @GetMapping("/user-trend")
    public Result<List<Map<String, Object>>> getUserTrend(@RequestParam(defaultValue = "7") int days) {
        return Result.success(dashboardService.getUserTrend(days));
    }

    @GetMapping("/hourly-registration")
    public Result<Map<String, Object>> getHourlyRegistration() {
        return Result.success(dashboardService.getHourlyRegistration());
    }

    @GetMapping("/today-sales-distribution")
    public Result<List<Map<String, Object>>> getTodaySalesDistribution() {
        return Result.success(dashboardService.getTodaySalesDistribution(null));
    }
}
