package com.petclinic.record.dto;

import com.petclinic.record.entity.LabReport;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 检验报告（检查单）视图对象。content 为解密后的明文。
 */
@Data
public class LabReportVO {

    private Long id;
    private Long petId;
    /** 报告类型：血常规/生化/影像 */
    private String reportType;
    /** 报告内容（解密后明文） */
    private String content;
    /** 附件 URL（对象存储） */
    private String attachmentUrl;
    private LocalDateTime createdAt;

    public static LabReportVO from(LabReport r, String decryptedContent) {
        LabReportVO vo = new LabReportVO();
        vo.setId(r.getId());
        vo.setPetId(r.getPetId());
        vo.setReportType(r.getReportType());
        vo.setContent(decryptedContent);
        vo.setAttachmentUrl(r.getAttachmentUrl());
        vo.setCreatedAt(r.getCreatedAt());
        return vo;
    }
}
