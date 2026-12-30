package com.example.position.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.position.entity.UserDevice;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UserDeviceMapper extends BaseMapper<UserDevice> {

    /**
     * 绑定用户与设备：不存在则插入，已存在（含逻辑删除）则恢复并更新关系类型
     * <p>唯一索引 uk_user_device(user_id, device_id) 不区分 deleted，逻辑删除后重新绑定需复用原记录。</p>
     */
    @Insert("INSERT INTO user_device (user_id, device_id, relation_type, deleted) "
            + "VALUES (#{userId}, #{deviceId}, #{relationType}, 0) "
            + "ON DUPLICATE KEY UPDATE deleted = 0, relation_type = VALUES(relation_type)")
    int bind(@Param("userId") Long userId, @Param("deviceId") Long deviceId,
             @Param("relationType") Integer relationType);
}
