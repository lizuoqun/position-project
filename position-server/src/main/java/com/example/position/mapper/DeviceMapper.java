package com.example.position.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.position.entity.Device;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface DeviceMapper extends BaseMapper<Device> {

    /**
     * 统计设备编号占用数量（含已逻辑删除记录）
     * <p>device 表的唯一索引 uk_device_no 不区分 deleted，逻辑删除的设备编号仍被占用。</p>
     */
    @Select("SELECT COUNT(*) FROM device WHERE device_no = #{deviceNo} AND id <> #{excludeId}")
    long countDeviceNoIncludeDeleted(@Param("deviceNo") String deviceNo, @Param("excludeId") long excludeId);
}
