package com.petclinic.appointment.controller;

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
}
