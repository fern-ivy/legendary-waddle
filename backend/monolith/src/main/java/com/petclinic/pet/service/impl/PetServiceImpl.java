package com.petclinic.pet.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petclinic.common.error.BizException;
import com.petclinic.common.error.ErrorCode;
import com.petclinic.common.tenant.TenantContext;
import com.petclinic.common.tenant.TenantUser;
import com.petclinic.pet.dto.PetCreateRequest;
import com.petclinic.pet.dto.PetOwnerVO;
import com.petclinic.pet.dto.PetQueryRequest;
import com.petclinic.pet.dto.PetUpdateRequest;
import com.petclinic.pet.dto.PetVO;
import com.petclinic.pet.entity.Pet;
import com.petclinic.pet.mapper.PetMapper;
import com.petclinic.pet.service.PetService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 宠物档案业务实现。
 *
 * <p><b>越权防护</b>：{@code ownerId} 一律从 {@link TenantContext#userId()} 取，不信任前端；
 * 查询/更新/删除时校验宠物归属，防止横向越权（A 用户操作 B 用户的宠物）。</p>
 */
@Service
@RequiredArgsConstructor
public class PetServiceImpl implements PetService {

    private final PetMapper petMapper;

    @Override
    @Transactional
    public PetVO create(PetCreateRequest request) {
        Long ownerId = requireLoginUserId();

        Pet pet = new Pet();
        pet.setOwnerId(ownerId);
        pet.setName(request.getName());
        pet.setSpecies(request.getSpecies());
        pet.setBreed(request.getBreed());
        pet.setGender(request.getGender());
        pet.setBirthDate(request.getBirthDate());
        pet.setWeightKg(request.getWeightKg());
        pet.setAvatarUrl(request.getAvatarUrl());
        // tenant_id / created_at / updated_at / deleted 由拦截器与 MetaObjectHandler 自动填充

        petMapper.insert(pet);
        return PetVO.from(pet);
    }

    @Override
    public IPage<PetVO> page(PetQueryRequest request) {
        Long ownerId = requireLoginUserId();

        LambdaQueryWrapper<Pet> wrapper = new LambdaQueryWrapper<Pet>()
                .eq(!isStaff(), Pet::getOwnerId, ownerId)
                .eq(StringUtils.hasText(request.getSpecies()), Pet::getSpecies, request.getSpecies())
                .like(StringUtils.hasText(request.getKeyword()), Pet::getName, request.getKeyword())
                .orderByDesc(Pet::getId);

        IPage<Pet> page = petMapper.selectPage(
                new Page<>(request.getPageNum(), request.getPageSize()), wrapper);

        return page.convert(PetVO::from);
    }

    @Override
    public PetVO getById(Long id) {
        Pet pet = petMapper.selectById(id);
        if (pet == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "宠物不存在");
        }
        // 工作人员（医生/管理员/医院）可跨主人查看宠物；主人仅可查看自己名下宠物
        if (!isStaff() && !pet.getOwnerId().equals(requireLoginUserId())) {
            throw new BizException(ErrorCode.NOT_FOUND, "宠物不存在");
        }
        return PetVO.from(pet);
    }

    @Override
    @Transactional
    public PetVO update(Long id, PetUpdateRequest request) {
        Pet pet = requireOwnedPet(id);

        if (request.getName() != null) {
            pet.setName(request.getName());
        }
        if (request.getBreed() != null) {
            pet.setBreed(request.getBreed());
        }
        if (request.getGender() != null) {
            pet.setGender(request.getGender());
        }
        if (request.getBirthDate() != null) {
            pet.setBirthDate(request.getBirthDate());
        }
        if (request.getWeightKg() != null) {
            pet.setWeightKg(request.getWeightKg());
        }
        if (request.getAvatarUrl() != null) {
            pet.setAvatarUrl(request.getAvatarUrl());
        }

        petMapper.updateById(pet);
        return PetVO.from(pet);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        requireOwnedPet(id);
        // @TableLogic 会把 deleteById 转为 UPDATE deleted=1（逻辑删除）
        petMapper.deleteById(id);
    }

    @Override
    public PetOwnerVO getOwner(Long id) {
        // 内部服务间调用：只读归属，不做主人校验（调用方自行判断权限）
        Pet pet = petMapper.selectById(id);
        if (pet == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "宠物不存在");
        }
        return new PetOwnerVO(pet.getId(), pet.getOwnerId());
    }

    /** 取当前登录用户 ID，未登录则抛异常 */
    private Long requireLoginUserId() {
        Long userId = TenantContext.userId();
        if (userId == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "未登录");
        }
        return userId;
    }

    /** 当前请求是否为「工作人员」（医生/管理员/医院），可跨主人查看宠物 */
    private boolean isStaff() {
        TenantUser user = TenantContext.get();
        if (user == null || user.getRoles() == null || user.getRoles().isEmpty()) {
            return false;
        }
        return user.getRoles().contains("VET")
                || user.getRoles().contains("ADMIN")
                || user.getRoles().contains("HOSPITAL");
    }

    /** 查询宠物并校验归属（仅本人可操作），不存在或非本人一律返回「宠物不存在」避免越权探测 */
    private Pet requireOwnedPet(Long id) {
        Pet pet = petMapper.selectById(id);
        if (pet == null || !pet.getOwnerId().equals(requireLoginUserId())) {
            throw new BizException(ErrorCode.NOT_FOUND, "宠物不存在");
        }
        return pet;
    }
}
