package com.petclinic.ai.service;

import com.petclinic.ai.dto.DiseaseHint;
import com.petclinic.ai.dto.TriageResult;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 内置规则问诊引擎（降级方案）。
 *
 * <p>当未配置 DeepSeek API Key 或 PgVector 不可用时，由本引擎提供
 * 「智能分诊 + 医疗问答」的兜底能力，保证服务可启动、可演示。</p>
 *
 * <p><b>专业依据</b>：知识整理自中国知网（CNKI）及其收录的中国农业大学
 * 教学动物医院、华中农业大学动物医院等权威临床资料，详见知识库文档。</p>
 *
 * <p>注意：本引擎仅做关键词匹配的初步分诊，<b>不构成诊断</b>；
 * 真实大模型接入后由 RAG 引擎取代。</p>
 */
@Service
public class RuleTriageEngine {

    private static final List<DiseaseRule> RULES = Arrays.asList(
            new DiseaseRule("犬细小病毒病", "内科", 1,
                    new String[]{"吐", "呕吐", "腹泻", "血便", "番茄酱", "腥臭", "精神", "发烧", "发热", "幼犬", "拉"},
                    new String[]{"番茄酱", "血便", "腥臭", "幼犬", "不吃不喝"}),
            new DiseaseRule("猫瘟（猫泛白细胞减少症）", "内科", 1,
                    new String[]{"吐", "呕吐", "腹泻", "发烧", "发热", "精神", "厌食", "不吃", "幼猫", "拉"},
                    new String[]{"幼猫", "高热", "血便", "不吃不喝"}),
            new DiseaseRule("猫下泌尿道综合征（FLUTD）", "外科", 1,
                    new String[]{"尿", "排尿", "尿频", "尿血", "血尿", "尿闭", "猫砂", "蹲", "舔下体", "舔屁股"},
                    new String[]{"尿闭", "无尿", "排不出", "膀胱胀"}),
            new DiseaseRule("急性胃肠炎", "内科", 2,
                    new String[]{"吐", "呕吐", "腹泻", "拉稀", "软便", "食欲", "不吃", "拒食", "肚子", "腹痛", "便"},
                    new String[]{"番茄酱样血便", "便血", "吐血", "腥臭"}),
            new DiseaseRule("消化道异物 / 梗阻", "外科", 2,
                    new String[]{"吐", "呕吐", "异物", "吞", "骨头", "玩具", "不吃", "便秘", "弓背", "腹痛", "干呕"},
                    new String[]{"误食异物", "频繁干呕", "腹胀", "不排便"}),
            new DiseaseRule("上呼吸道感染（猫鼻支/犬窝咳）", "内科", 2,
                    new String[]{"咳", "咳嗽", "喷嚏", "打喷嚏", "流鼻涕", "鼻", "呼吸", "喘", "眼屎", "流涎", "发烧", "发热"},
                    new String[]{"呼吸困难", "喘", "紫绀", "张口呼吸"}),
            new DiseaseRule("外伤 / 骨科（骨折、跛行）", "外科", 2,
                    new String[]{"跛", "腿", "骨折", "外伤", "摔", "撞", "流血", "伤口", "瘸", "肿"},
                    new String[]{"开放性骨折", "大出血", "无法站立"}),
            new DiseaseRule("过敏性皮炎 / 真菌螨虫皮肤病", "皮肤科", 3,
                    new String[]{"痒", "瘙痒", "抓", "挠", "掉毛", "脱毛", "红疹", "皮屑", "癣", "红肿", "结痂", "皮肤"},
                    new String[]{"溃烂", "流脓", "大面积脱毛"}),
            new DiseaseRule("慢性肾病 / 肾脏疾病", "内科", 3,
                    new String[]{"多饮", "多尿", "喝水多", "体重下降", "消瘦", "尿多", "没精神", "口臭", "贫血"},
                    new String[]{"无尿", "尿闭"}),
            new DiseaseRule("外耳炎 / 耳螨", "影像科", 3,
                    new String[]{"耳", "耳朵", "甩头", "摇头", "抓耳", "异味", "分泌物", "耳屎"},
                    new String[]{"平衡失调", "歪头", "流脓"})
    );

    /**
     * 智能分诊：症状关键词 → 匹配疾病 → 按权重排序 → 取最高科室。
     */
    public TriageResult triage(String symptom, String species) {
        String text = symptom == null ? "" : symptom;
        List<ScoredDisease> scored = new ArrayList<>();
        for (DiseaseRule rule : RULES) {
            double score = 0;
            for (String k : rule.keywords) {
                if (text.contains(k)) {
                    score += k.length() >= 2 ? 2 : 1;
                }
            }
            for (String r : rule.redlines) {
                if (text.contains(r)) {
                    score += 6;
                }
            }
            if (score > 0) {
                scored.add(new ScoredDisease(rule, score));
            }
        }
        scored.sort(Comparator.comparingDouble((ScoredDisease s) -> s.score).reversed());

        TriageResult result = new TriageResult();
        result.setDegraded(true);
        if (scored.isEmpty()) {
            result.setDept("内科");
            result.setConfidence(0.3);
            result.setEmergency(4);
            result.setEmergencyLabel("常规咨询");
            result.setDiseases(List.of());
            result.setAdvice("暂未匹配到明确症状，建议补充持续时间、频次、体温、进食饮水情况后重新咨询；若症状持续或加重请及时就医。");
            return result;
        }

        DiseaseRule primary = scored.get(0).rule;
        int emergency = scored.stream().mapToInt(s -> s.rule.urgent).min().orElse(4);
        result.setDept(primary.dept);
        result.setConfidence(Math.min(0.95, 0.5 + scored.get(0).score * 0.05));
        result.setEmergency(emergency);
        result.setEmergencyLabel(emergencyLabel(emergency));
        result.setDiseases(scored.stream().limit(3)
                .map(s -> new DiseaseHint(s.rule.name, s.rule.dept, s.score))
                .collect(Collectors.toList()));
        result.setAdvice(primary.advice());
        return result;
    }

    /**
     * 医疗问答（降级）：基于内置知识摘要作答，明确提示为规则引擎结果。
     */
    public String answer(String question) {
        TriageResult t = triage(question, null);
        if (t.getDiseases().isEmpty()) {
            return "【降级模式 · 内置规则引擎】抱歉，当前未接入大模型，也暂未匹配到相关知识。"
                    + "建议补充症状细节（持续时间、频次、体温、进食情况），或配置 DeepSeek 后获得完整知识问答能力。";
        }
        DiseaseHint top = t.getDiseases().get(0);
        return "【降级模式 · 内置规则引擎】根据您的描述，初步匹配到疑似方向："
                + top.getName() + "（建议科室：" + top.getDept() + "，就医紧急程度：" + t.getEmergencyLabel() + "）。"
                + t.getAdvice()
                + " 说明：此为规则关键词匹配结果，仅供科普参考，不构成诊断，紧急情况请立即就医。"
                + "配置 DeepSeek 与知识库后，将获得基于知识片段、带引用来源的完整回答。";
    }

    private static String emergencyLabel(int e) {
        switch (e) {
            case 1: return "立即急诊";
            case 2: return "当天就医";
            case 3: return "24-48 小时内就医";
            default: return "常规预约";
        }
    }

    /** 疾病规则 */
    private static class DiseaseRule {
        final String name;
        final String dept;
        final int urgent;
        final String[] keywords;
        final String[] redlines;

        DiseaseRule(String name, String dept, int urgent, String[] keywords, String[] redlines) {
            this.name = name;
            this.dept = dept;
            this.urgent = urgent;
            this.keywords = keywords;
            this.redlines = redlines;
        }

        String advice() {
            switch (name) {
                case "犬细小病毒病":
                    return "幼犬呕吐+番茄酱样血便高度疑似细小，需立即急诊；途中注意保暖隔离，排泄物用次氯酸钠消毒。";
                case "猫瘟（猫泛白细胞减少症）":
                    return "幼猫突发高热+呕吐+血便高度疑似猫瘟，需当天做试纸检测并住院监护，用品次氯酸消毒。";
                case "猫下泌尿道综合征（FLUTD）":
                    return "超过 12 小时排不出尿、膀胱胀大、精神萎靡随时可致肾衰竭，需立即就近急诊导尿。";
                case "急性胃肠炎":
                    return "禁食 8–12 小时少量补温水；若超过 24 小时或出现血便、完全拒食拒水，需尽快就医补液。";
                case "消化道异物 / 梗阻":
                    return "禁食禁水，勿自行催吐；疑似吞入异物或频繁干呕需尽快就医，影像判断是否手术取出。";
                case "上呼吸道感染（猫鼻支/犬窝咳）":
                    return "保持温暖通风，清理眼鼻分泌物；持续打喷嚏+脓性鼻涕或发热建议 48 小时内就诊。";
                case "外伤 / 骨科（骨折、跛行）":
                    return "限制活动，小伤口碘伏消毒；开放性骨折、大出血或无法站立需立即急诊。";
                case "过敏性皮炎 / 真菌螨虫皮肤病":
                    return "保持皮肤干燥，戴伊丽莎白圈防抓挠，定期驱虫；反复瘙痒建议做皮肤刮片/真菌镜检。";
                case "慢性肾病 / 肾脏疾病":
                    return "提供低磷优质蛋白处方饮食，保证饮水；多饮多尿+消瘦建议 1–2 周内体检评估肾功能。";
                case "外耳炎 / 耳螨":
                    return "勿用棉签深掏耳道，保持干爽；反复甩头或分泌物增多建议做耳镜与分泌物检查。";
                default:
                    return "建议及时就医由执业兽医师面诊。";
            }
        }
    }

    private static class ScoredDisease {
        final DiseaseRule rule;
        final double score;

        ScoredDisease(DiseaseRule rule, double score) {
            this.rule = rule;
            this.score = score;
        }
    }
}
