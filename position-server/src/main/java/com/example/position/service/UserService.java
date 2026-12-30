package com.example.position.service;

import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.position.common.BusinessException;
import com.example.position.common.PageResult;
import com.example.position.dto.ProfileUpdateRequest;
import com.example.position.dto.UserQuery;
import com.example.position.dto.UserSaveRequest;
import com.example.position.entity.SysUser;
import com.example.position.entity.SysUserRole;
import com.example.position.entity.UserDevice;
import com.example.position.mapper.SysUserMapper;
import com.example.position.mapper.SysUserRoleMapper;
import com.example.position.mapper.UserDeviceMapper;
import com.example.position.security.DataScopeHelper;
import com.example.position.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 用户管理服务：增删改查、启停用、重置密码
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final UserDeviceMapper userDeviceMapper;
    private final DataScopeHelper dataScopeHelper;
    private final FileService fileService;

    /** 内置超级管理员账号，禁止删除，避免系统无管理员可用 */
    private static final String BUILTIN_ADMIN = "admin";

    /** 分页查询用户（脱敏） */
    public PageResult<UserVO> pageUsers(UserQuery query) {
        long pageNum = Math.max(query.getPageNum(), 1);
        long pageSize = normalizePageSize(query.getPageSize());

        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
                .like(StringUtils.hasText(query.getUsername()), SysUser::getUsername, query.getUsername())
                .like(StringUtils.hasText(query.getNickname()), SysUser::getNickname, query.getNickname())
                .like(StringUtils.hasText(query.getPhone()), SysUser::getPhone, query.getPhone())
                .eq(query.getStatus() != null, SysUser::getStatus, query.getStatus())
                .orderByAsc(SysUser::getId);

        Page<SysUser> page = userMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        return new PageResult<>(
                page.getRecords().stream().map(UserVO::from).toList(),
                page.getTotal(),
                page.getCurrent(),
                page.getSize());
    }

    /** 用户详情（脱敏，附带是否超级管理员标识） */
    public UserVO getUser(Long id) {
        SysUser user = requireUser(id);
        UserVO vo = UserVO.from(user);
        vo.setAdmin(dataScopeHelper.isSuperAdmin(user.getId()));
        return vo;
    }

    /** 新增或修改用户 */
    @Transactional(rollbackFor = Exception.class)
    public void saveUser(UserSaveRequest req) {
        String username = req.getUsername().trim();
        String phone = trimToNull(req.getPhone());

        checkUsernameUnique(username, req.getId());
        if (phone != null) {
            checkPhoneUnique(phone, req.getId());
        }

        if (req.getId() == null) {
            // 新增：密码必填并加密
            if (!StringUtils.hasText(req.getPassword())) {
                throw new BusinessException("新增用户必须设置初始密码");
            }
            SysUser entity = new SysUser();
            applyCommonFields(entity, req, username, phone);
            entity.setPasswordHash(BCrypt.hashpw(req.getPassword()));
            entity.setStatus(req.getStatus() == null ? 1 : req.getStatus());
            userMapper.insert(entity);
            return;
        }

        // 修改：仅更新基本资料，不动密码 / 会话版本号 / 登录信息
        SysUser existing = requireUser(req.getId());
        if (BUILTIN_ADMIN.equals(existing.getUsername()) && !BUILTIN_ADMIN.equals(username)) {
            throw new BusinessException("内置管理员账号不允许修改登录名");
        }
        SysUser entity = new SysUser();
        entity.setId(req.getId());
        applyCommonFields(entity, req, username, phone);
        entity.setStatus(req.getStatus() == null ? existing.getStatus() : req.getStatus());
        userMapper.updateById(entity);
        // 头像变更后清理旧文件（仅本系统上传的头像，且确认无其他用户引用）
        String oldAvatar = existing.getAvatar();
        if (oldAvatar != null && !oldAvatar.equals(entity.getAvatar())) {
            fileService.cleanupAvatarIfUnused(oldAvatar);
        }
    }

    /** 删除用户（逻辑删除），同步逻辑删除其角色/设备绑定；内置管理员禁止删除 */
    @Transactional(rollbackFor = Exception.class)
    public void deleteUser(Long id) {
        SysUser user = requireUser(id);
        if (BUILTIN_ADMIN.equals(user.getUsername())) {
            throw new BusinessException("内置管理员账号不允许删除");
        }
        // 同步逻辑删除该用户的角色/设备绑定，避免残留关联
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getUserId, id));
        userDeviceMapper.delete(new LambdaQueryWrapper<UserDevice>()
                .eq(UserDevice::getUserId, id));
        userMapper.deleteById(id);
        fileService.cleanupAvatarIfUnused(user.getAvatar());
    }

    /** 启用 / 禁用用户；内置管理员禁止禁用 */
    public void changeStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException("状态值只能为 1(正常) 或 0(禁用)");
        }
        SysUser user = requireUser(id);
        if (BUILTIN_ADMIN.equals(user.getUsername()) && status == 0) {
            throw new BusinessException("内置管理员账号不允许禁用");
        }
        userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, id)
                .set(SysUser::getStatus, status));
    }

    /** 修改当前登录用户的个人资料（仅昵称/手机号/邮箱/头像） */
    @Transactional(rollbackFor = Exception.class)
    public void updateProfile(Long userId, ProfileUpdateRequest req) {
        SysUser existing = requireUser(userId);
        String phone = trimToNull(req.getPhone());
        if (phone != null) {
            checkPhoneUnique(phone, userId);
        }
        String newAvatar = trimToNull(req.getAvatar());
        // 显式 set，支持清空可空字段
        userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, userId)
                .set(SysUser::getNickname, trimToNull(req.getNickname()))
                .set(SysUser::getPhone, phone)
                .set(SysUser::getEmail, trimToNull(req.getEmail()))
                .set(SysUser::getAvatar, newAvatar));
        // 头像变更后清理旧文件（仅本系统上传的头像，且确认无其他用户引用）
        String oldAvatar = existing.getAvatar();
        if (oldAvatar != null && !oldAvatar.equals(newAvatar)) {
            fileService.cleanupAvatarIfUnused(oldAvatar);
        }
    }

    /** 重置密码（BCrypt 加密） */
    public void resetPassword(Long id, String rawPassword) {
        requireUser(id);
        if (!StringUtils.hasText(rawPassword)) {
            throw new BusinessException("新密码不能为空");
        }
        userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, id)
                .set(SysUser::getPasswordHash, BCrypt.hashpw(rawPassword)));
    }

    // ------------------------------------------------------------------
    // 内部方法
    // ------------------------------------------------------------------

    private SysUser requireUser(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        return user;
    }

    private void checkUsernameUnique(String username, Long excludeId) {
        long excluded = excludeId == null ? 0L : excludeId;
        if (userMapper.countUsernameIncludeDeleted(username, excluded) > 0) {
            throw new BusinessException("登录账号已存在（含已删除用户）：" + username);
        }
    }

    private void checkPhoneUnique(String phone, Long excludeId) {
        long excluded = excludeId == null ? 0L : excludeId;
        if (userMapper.countPhoneIncludeDeleted(phone, excluded) > 0) {
            throw new BusinessException("手机号已存在（含已删除用户）：" + phone);
        }
    }

    private void applyCommonFields(SysUser entity, UserSaveRequest req, String username, String phone) {
        entity.setUsername(username);
        entity.setNickname(trimToNull(req.getNickname()));
        entity.setPhone(phone);
        entity.setEmail(trimToNull(req.getEmail()));
        entity.setAvatar(trimToNull(req.getAvatar()));
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private long normalizePageSize(long pageSize) {
        if (pageSize < 1) {
            return 10;
        }
        return Math.min(pageSize, 100);
    }
}
