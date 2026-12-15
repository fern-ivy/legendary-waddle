package com.petclinic.appointment.dto;

import com.petclinic.appointment.entity.Appointment;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 预约单视图对象（前端「我的预约」展示）。
 */
@Data
public class AppointmentVO {

    private Long id;
    private String appointmentNo;
    private Long petId;
    private Long vetId;
    private Long scheduleId;
    private String status;
    private String triageResult;
    private LocalDateTime createdAt;
    private LocalDateTime paidAt;
    private LocalDateTime scheduleStart;
    private LocalDateTime scheduleEnd;

    public static AppointmentVO from(Appointment a) {
        AppointmentVO vo = new AppointmentVO();
        vo.setId(a.getId());
        vo.setAppointmentNo(a.getAppointmentNo());
        vo.setPetId(a.getPetId());
        vo.setVetId(a.getVetId());
        vo.setScheduleId(a.getScheduleId());
        vo.setStatus(a.getStatus());
        vo.setTriageResult(a.getTriageResult());
        vo.setCreatedAt(a.getCreatedAt());
        vo.setPaidAt(a.getPaidAt());
        return vo;
    }
}
