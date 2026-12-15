package com.petclinic.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 疑似疾病提示。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DiseaseHint {

    /** 疾病名 */
    private String name;

    /** 对应科室 */
    private String dept;

    /** 匹配得分 */
    private double score;
}
