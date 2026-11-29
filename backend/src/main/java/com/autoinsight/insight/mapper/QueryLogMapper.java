package com.autoinsight.insight.mapper;

import com.autoinsight.insight.entity.QueryLog;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface QueryLogMapper {

    int insert(QueryLog log);

    List<QueryLog> selectRecentByUser(@Param("userId") Long userId, @Param("limit") int limit);
}
