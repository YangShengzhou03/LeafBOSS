package com.leafboss.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.leafboss.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface UserMapper extends BaseMapper<User> {

    /** 按天统计新增用户数 */
    @Select("SELECT DATE(registered_at) AS day, COUNT(*) AS cnt FROM users " +
            "WHERE registered_at >= #{start} AND registered_at < #{end} GROUP BY DATE(registered_at)")
    List<Map<String, Object>> countDailyRegistered(@Param("start") LocalDateTime start,
                                                   @Param("end") LocalDateTime end);

    /** 按小时统计新增用户数，用于注册高峰监控 */
    @Select("SELECT HOUR(registered_at) AS hr, COUNT(*) AS cnt FROM users " +
            "WHERE registered_at >= #{start} AND registered_at < #{end} GROUP BY HOUR(registered_at)")
    List<Map<String, Object>> countHourlyRegistered(@Param("start") LocalDateTime start,
                                                    @Param("end") LocalDateTime end);
}
