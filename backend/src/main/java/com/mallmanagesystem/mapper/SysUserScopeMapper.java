package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.SysUserScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysUserScopeMapper extends BaseMapper<SysUserScope> {

    List<SysUserScope> selectByHolder(@Param("holderType") String holderType,
                                      @Param("holderId") Long holderId,
                                      @Param("permissionType") String permissionType);

    int deleteByHolder(@Param("holderType") String holderType,
                       @Param("holderId") Long holderId);
}
