package com.example.position.vo;

import com.example.position.entity.SysRole;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 角色对外展示对象
 */
@Data
public class RoleVO {

    private Long id;
    private String roleName;
    private String roleCode;
    private Integer sort;
    private Integer status;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static RoleVO from(SysRole role) {
        RoleVO vo = new RoleVO();
        vo.setId(role.getId());
        vo.setRoleName(role.getRoleName());
        vo.setRoleCode(role.getRoleCode());
        vo.setSort(role.getSort());
        vo.setStatus(role.getStatus());
        vo.setRemark(role.getRemark());
        vo.setCreatedAt(role.getCreatedAt());
        vo.setUpdatedAt(role.getUpdatedAt());
        return vo;
    }
}
