package com.petclinic.appointment.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.appointment.dto.AppointmentVO;
import com.petclinic.appointment.dto.CreateAppointmentRequest;
import com.petclinic.appointment.entity.Appointment;
import com.petclinic.appointment.service.AppointmentService;
import com.petclinic.common.api.Result;
import com.petclinic.common.error.BizException;
import com.petclinic.common.error.ErrorCode;
import com.petclinic.appointment.mapper.AppointmentMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 预约接口。
 */
@RestController
@RequestMapping("/appointments")
@RequiredArgsConstructor
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final AppointmentMapper appointmentMapper;

    /**
     * P0：创建预约（防超卖核心入口）。
     */
    @PostMapping
    public Result<Appointment> create(@Valid @RequestBody CreateAppointmentRequest request) {
        Appointment appointment = appointmentService.createAppointment(
                request.getScheduleId(), request.getPetId(), request.getVetId());
        return Result.ok(appointment);
    }

    /**
     * 分页查询当前登录用户的预约单（「我的预约」）。
     */
    @GetMapping("/mine")
    public Result<IPage<AppointmentVO>> mine(@RequestParam(defaultValue = "1") long pageNum,
                                             @RequestParam(defaultValue = "20") long pageSize) {
        return Result.ok(appointmentService.pageMine(pageNum, pageSize));
    }

    /**
     * P0：按业务单号查询预约。
     */
    @GetMapping("/{appointmentNo}")
    public Result<Appointment> getByNo(@PathVariable String appointmentNo) {
        Appointment appointment = appointmentMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Appointment>()
                        .eq(Appointment::getAppointmentNo, appointmentNo));
        if (appointment == null) {
            throw new BizException(ErrorCode.APPOINTMENT_NOT_FOUND);
        }
        return Result.ok(appointment);
    }

    /**
     * 用户主动取消预约（释放号源，DB + Redis）。
     */
    @PostMapping("/{id}/cancel")
    public Result<Appointment> cancel(@PathVariable Long id) {
        return Result.ok(appointmentService.cancelAppointment(id));
    }

    /**
     * 模拟支付：把「待支付」预约单流转为「已支付」。
     */
    @PostMapping("/{id}/pay")
    public Result<Appointment> pay(@PathVariable Long id) {
        return Result.ok(appointmentService.payAppointment(id));
    }

    /**
     * 待接诊列表：按医生 ID 查「已支付待接诊」预约单。
     * vetId 可选——为空时返回全院（当前租户内）所有待接诊单，供医院端总览。
     * date 可选（yyyy-MM-dd）——按号源就诊日期过滤，为空时不限日期。
     */
    @GetMapping("/vet/pending")
    public Result<IPage<AppointmentVO>> vetPending(@RequestParam(required = false) Long vetId,
                                                   @RequestParam(required = false)
                                                   @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
                                                   java.time.LocalDate date,
                                                   @RequestParam(defaultValue = "1") long pageNum,
                                                   @RequestParam(defaultValue = "50") long pageSize) {
        return Result.ok(appointmentService.pageVetPending(vetId, date, pageNum, pageSize));
    }

    /**
     * 医生完成接诊：把「已支付」预约单流转为「已完成」。
     */
    @PostMapping("/{id}/complete")
    public Result<Appointment> complete(@PathVariable Long id, @RequestParam Long vetId) {
        return Result.ok(appointmentService.completeAppointment(id, vetId));
    }
}
