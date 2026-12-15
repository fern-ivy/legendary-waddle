package com.petclinic.ai.dto;

import lombok.Data;

import java.util.List;

/**
 * 分诊请求。
 */
@Data
public class TriageRequest {

    /** 症状描述（必填） */
    private String symptom;

    /** 宠物物种：犬 / 猫 / 其他 */
    private String species;
}
