package com.petclinic.appointment.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.appointment.dto.CreateScheduleRequest;
import com.petclinic.appointment.entity.Schedule;
import com.petclinic.appointment.service.ScheduleService;
import com.petclinic.appointment.dto.ScheduleVO;
import com.petclinic.common.api.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;

/**
 * 排班号源接口（管理端生成号源 + 预热库存，供压测/演示使用）。
 */
@RestController
@RequestMapping("/schedules")
@RequiredArgsConstructor
public class ScheduleController {

    private final ScheduleService scheduleService;
    private final StringRedisTemplate redisTemplate;

    /** 创建排班并预热 Redis 库存 */
    @PostMapping
    public Result<Schedule> create(@Valid @RequestBody CreateScheduleRequest request) {
        return Result.ok(scheduleService.createSchedule(request));
    }

    /** 分页查询可预约号源列表（前端预约大厅） */
    @GetMapping
    public Result<IPage<ScheduleVO>> page(@RequestParam(defaultValue = "1") long pageNum,
                                          @RequestParam(defaultValue = "20") long pageSize) {
        return Result.ok(scheduleService.pageAvailable(pageNum, pageSize));
    }

    /** 查询某个号源的 Redis 库存（用于压测对账） */
    @GetMapping("/{scheduleId}/stock")
    public Result<StockView> stock(@PathVariable Long scheduleId) {
        String stock = redisTemplate.opsForValue().get("stock:schedule:" + scheduleId);
        String max = redisTemplate.opsForValue().get("stock:schedule:" + scheduleId + ":max");
        return Result.ok(new StockView(scheduleId, stock, max));
    }

    /** 库存视图 */
    public record StockView(Long scheduleId, String remain, String max) {
    }
}
