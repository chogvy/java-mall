package com.freshmart.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.freshmart.order.entity.DeadLetterMessage;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DeadLetterMessageMapper extends BaseMapper<DeadLetterMessage> {
}
