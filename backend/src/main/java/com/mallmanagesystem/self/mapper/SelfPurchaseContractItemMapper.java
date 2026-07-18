package com.mallmanagesystem.self.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.self.entity.SelfPurchaseContractItem;
import com.mallmanagesystem.self.vo.SelfPurchaseContractItemVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SelfPurchaseContractItemMapper extends BaseMapper<SelfPurchaseContractItem> {

    List<SelfPurchaseContractItemVO> selectByProductId(@Param("productId") Long productId);
}
