package com.petclinic.vet.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petclinic.appointment.entity.Schedule;
import com.petclinic.appointment.mapper.ScheduleMapper;
import com.petclinic.common.error.BizException;
import com.petclinic.common.error.ErrorCode;
import com.petclinic.record.entity.MedicalRecord;
import com.petclinic.record.entity.Prescription;
import com.petclinic.record.mapper.MedicalRecordMapper;
import com.petclinic.record.mapper.PrescriptionMapper;
import com.petclinic.vet.dto.VetCreateRequest;
import com.petclinic.vet.dto.VetOverviewVO;
import com.petclinic.vet.dto.VetQueryRequest;
import com.petclinic.vet.dto.VetUpdateRequest;
import com.petclinic.vet.dto.VetVO;
import com.petclinic.vet.entity.Vet;
import com.petclinic.vet.entity.VetSpecialty;
import com.petclinic.vet.mapper.VetMapper;
import com.petclinic.vet.mapper.VetSpecialtyMapper;
import com.petclinic.vet.service.VetService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 医生业务实现。
 *
 * <p>专长（vet_specialties）与医生是一对多关系，随医生 CRUD 联动维护：
 * 创建时批量插入，更新时先删后插，删除时连带清理。</p>
 */
@Service
@RequiredArgsConstructor
public class VetServiceImpl implements VetService {

    private final VetMapper vetMapper;
    private final VetSpecialtyMapper vetSpecialtyMapper;
    private final MedicalRecordMapper medicalRecordMapper;
    private final PrescriptionMapper prescriptionMapper;
    private final ScheduleMapper scheduleMapper;

    @Override
    @Transactional
    public VetVO create(VetCreateRequest request) {
        Vet vet = new Vet();
        vet.setUserId(request.getUserId());
        vet.setRealName(request.getRealName());
        vet.setTitle(request.getTitle());
        vet.setLicenseNo(request.getLicenseNo());
        vet.setDepartment(request.getDepartment());
        vet.setAvatarUrl(request.getAvatarUrl());

        vetMapper.insert(vet);

        // 写专长（tenant_id 由拦截器自动填充）
        replaceSpecialties(vet.getId(), request.getSpecialties());

        VetVO vo = VetVO.from(vet);
        vo.setSpecialties(request.getSpecialties());
        return vo;
    }

    @Override
    public IPage<VetVO> page(VetQueryRequest request) {
        LambdaQueryWrapper<Vet> wrapper = new LambdaQueryWrapper<Vet>()
                .eq(request.getUserId() != null, Vet::getUserId, request.getUserId())
                .like(StringUtils.hasText(request.getKeyword()), Vet::getRealName, request.getKeyword())
                .orderByDesc(Vet::getId);

        IPage<Vet> page = vetMapper.selectPage(
                new Page<>(request.getPageNum(), request.getPageSize()), wrapper);

        // 逐条装载专长；专长过滤条件单独处理
        return page.convert(vet -> {
            VetVO vo = VetVO.from(vet);
            vo.setSpecialties(listSpecialties(vet.getId()));
            return vo;
        });
    }

    @Override
    public VetVO getById(Long id) {
        Vet vet = requireVet(id);
        VetVO vo = VetVO.from(vet);
        vo.setSpecialties(listSpecialties(id));
        return vo;
    }

    @Override
    @Transactional
    public VetVO update(Long id, VetUpdateRequest request) {
        Vet vet = requireVet(id);

        if (request.getRealName() != null) {
            vet.setRealName(request.getRealName());
        }
        if (request.getTitle() != null) {
            vet.setTitle(request.getTitle());
        }
        if (request.getLicenseNo() != null) {
            vet.setLicenseNo(request.getLicenseNo());
        }
        if (request.getDepartment() != null) {
            vet.setDepartment(request.getDepartment());
        }
        if (request.getAvatarUrl() != null) {
            vet.setAvatarUrl(request.getAvatarUrl());
        }

        vetMapper.updateById(vet);

        // 专长：null 不修改，否则先删后插（空列表即清空）
        if (request.getSpecialties() != null) {
            replaceSpecialties(id, request.getSpecialties());
        }

        VetVO vo = VetVO.from(vet);
        vo.setSpecialties(listSpecialties(id));
        return vo;
    }

    @Override
    @Transactional
    public void delete(Long id) {
        requireVet(id);
        // 清理专长 + 逻辑删除医生
        vetSpecialtyMapper.delete(new LambdaQueryWrapper<VetSpecialty>()
                .eq(VetSpecialty::getVetId, id));
        vetMapper.deleteById(id);
    }

    /** 查询医生，不存在则抛业务异常 */
    private Vet requireVet(Long id) {
        Vet vet = vetMapper.selectById(id);
        if (vet == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "医生不存在");
        }
        return vet;
    }

    /** 查询医生专长列表 */
    private List<String> listSpecialties(Long vetId) {
        return vetSpecialtyMapper.selectList(new LambdaQueryWrapper<VetSpecialty>()
                        .eq(VetSpecialty::getVetId, vetId))
                .stream()
                .map(VetSpecialty::getSpecialty)
                .collect(Collectors.toList());
    }

    /** 先删后插专长（幂等替换） */
    private void replaceSpecialties(Long vetId, List<String> specialties) {
        vetSpecialtyMapper.delete(new LambdaQueryWrapper<VetSpecialty>()
                .eq(VetSpecialty::getVetId, vetId));
        if (CollectionUtils.isEmpty(specialties)) {
            return;
        }
        for (String specialty : specialties) {
            if (!StringUtils.hasText(specialty)) {
                continue;
            }
            VetSpecialty vs = new VetSpecialty();
            vs.setVetId(vetId);
            vs.setSpecialty(specialty);
            vetSpecialtyMapper.insert(vs);
        }
    }

    /**
     * 医生总览（医院端）。
     *
     * <p>一次性把全部医生的病例数、排班、处方统计加载进内存后再聚合，
     * 避免 N+1 查询。数据规模（单租户内医生数量级）有限，可接受。</p>
     */
    @Override
    public List<VetOverviewVO> overview(String keyword) {
        // 1. 查医生列表
        LambdaQueryWrapper<Vet> vetWrapper = new LambdaQueryWrapper<Vet>()
                .like(StringUtils.hasText(keyword), Vet::getRealName, keyword)
                .orderByDesc(Vet::getId);
        List<Vet> vets = vetMapper.selectList(vetWrapper);
        if (CollectionUtils.isEmpty(vets)) {
            return new ArrayList<>();
        }
        List<Long> vetIds = vets.stream().map(Vet::getId).collect(Collectors.toList());

        // 2. 病例统计（vet_id -> 病例数）
        List<MedicalRecord> records = medicalRecordMapper.selectList(
                new LambdaQueryWrapper<MedicalRecord>().in(MedicalRecord::getVetId, vetIds));
        Map<Long, Long> caseCountMap = records.stream()
                .collect(Collectors.groupingBy(MedicalRecord::getVetId, Collectors.counting()));

        // 3. 处方统计：先按 record 归并（vet 下的 record -> 处方条目数）
        //    处方通过 record_id 关联到病例，再通过病例的 vet_id 关联到医生
        List<Prescription> prescriptions = new ArrayList<>();
        if (!records.isEmpty()) {
            List<Long> recordIds = records.stream().map(MedicalRecord::getId).collect(Collectors.toList());
            prescriptions = prescriptionMapper.selectList(
                    new LambdaQueryWrapper<Prescription>().in(Prescription::getRecordId, recordIds));
        }
        // record_id -> vet_id 映射
        Map<Long, Long> recordToVet = records.stream()
                .collect(Collectors.toMap(MedicalRecord::getId, MedicalRecord::getVetId));
        // vet_id -> 处方条目数 / 涉及病例数
        Map<Long, Long> prescItemCountMap = prescriptions.stream()
                .collect(Collectors.groupingBy(p -> recordToVet.get(p.getRecordId()),
                        Collectors.counting()));
        Map<Long, Long> prescRecordCountMap = prescriptions.stream()
                .filter(p -> recordToVet.containsKey(p.getRecordId()))
                .collect(Collectors.groupingBy(p -> recordToVet.get(p.getRecordId()),
                        Collectors.collectingAndThen(
                                Collectors.mapping(Prescription::getRecordId, Collectors.toSet()),
                                set -> (long) set.size())));

        // 4. 排班统计（未来排班 + 今日排班）
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime todayEnd = todayStart.plusDays(1);
        List<Schedule> schedules = scheduleMapper.selectList(
                new LambdaQueryWrapper<Schedule>().in(Schedule::getVetId, vetIds));
        // 未来排班条数
        Map<Long, Long> upcomingCountMap = schedules.stream()
                .filter(s -> s.getStartTime() != null && !s.getStartTime().isBefore(now))
                .collect(Collectors.groupingBy(Schedule::getVetId, Collectors.counting()));
        // 今日排班（聚合 total/remain）
        List<Schedule> todaySchedules = schedules.stream()
                .filter(s -> s.getStartTime() != null
                        && !s.getStartTime().isBefore(todayStart)
                        && s.getStartTime().isBefore(todayEnd))
                .collect(Collectors.toList());

        // 5. 组装 VO
        return vets.stream().map(vet -> {
            VetOverviewVO vo = new VetOverviewVO();
            vo.setId(vet.getId());
            vo.setUserId(vet.getUserId());
            vo.setRealName(vet.getRealName());
            vo.setTitle(vet.getTitle());
            vo.setLicenseNo(vet.getLicenseNo());
            vo.setDepartment(vet.getDepartment());
            vo.setAvatarUrl(vet.getAvatarUrl());
            vo.setSpecialties(listSpecialties(vet.getId()));
            vo.setCreatedAt(vet.getCreatedAt());

            vo.setCaseCount(caseCountMap.getOrDefault(vet.getId(), 0L));

            vo.setUpcomingScheduleCount(upcomingCountMap.getOrDefault(vet.getId(), 0L));

            int todayTotal = todaySchedules.stream()
                    .filter(s -> s.getVetId().equals(vet.getId()))
                    .mapToInt(s -> s.getTotalNum() == null ? 0 : s.getTotalNum())
                    .sum();
            int todayRemain = todaySchedules.stream()
                    .filter(s -> s.getVetId().equals(vet.getId()))
                    .mapToInt(s -> s.getRemainNum() == null ? 0 : s.getRemainNum())
                    .sum();
            vo.setOnDutyToday(todayTotal > 0);
            vo.setTodayTotalSlots(todayTotal);
            vo.setTodayRemainSlots(todayRemain);

            vo.setPrescriptionRecordCount(prescRecordCountMap.getOrDefault(vet.getId(), 0L));
            vo.setPrescriptionItemCount(prescItemCountMap.getOrDefault(vet.getId(), 0L));

            return vo;
        }).collect(Collectors.toList());
    }
}
