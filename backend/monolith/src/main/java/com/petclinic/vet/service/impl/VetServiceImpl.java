package com.petclinic.vet.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petclinic.common.error.BizException;
import com.petclinic.common.error.ErrorCode;
import com.petclinic.vet.dto.VetCreateRequest;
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

import java.util.List;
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

    @Override
    @Transactional
    public VetVO create(VetCreateRequest request) {
        Vet vet = new Vet();
        vet.setUserId(request.getUserId());
        vet.setRealName(request.getRealName());
        vet.setTitle(request.getTitle());
        vet.setLicenseNo(request.getLicenseNo());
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
}
