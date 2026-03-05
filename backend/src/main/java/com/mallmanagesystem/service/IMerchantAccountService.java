package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.dto.MerchantAccountCreateDTO;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.entity.SysUser;
import com.mallmanagesystem.vo.MerchantAccountVO;

import java.util.List;
import java.util.Map;

/**
 * 商户账号服务 - 自动开户与生命周期权限管理
 */
public interface IMerchantAccountService {

    /**
     * 合同生效时自动为商户创建/关联系统账号
     *
     * @param contract 已生效的合同
     * @return 创建或已存在的商户用户，无法创建时返回null
     */
    SysUser provisionMerchantAccount(MerchantContract contract);

    /**
     * 商户是否有已开业的铺位
     */
    boolean hasOpenedShop(Long merchantId);

    /**
     * 根据用户ID获取关联的商户ID
     */
    Long getMerchantIdByUserId(Long userId);

    /**
     * 根据商户ID查询关联的系统用户列表
     */
    List<Long> getUserIdsByMerchantId(Long merchantId);

    /**
     * 分页查询商户 + 关联账号列表
     */
    Page<MerchantAccountVO> getMerchantAccountPage(int page, int size, String keyword, String merchantStatus);

    /**
     * 创建商户账号
     * @return { username, password }
     */
    Map<String, String> createMerchantAccount(MerchantAccountCreateDTO dto);

    /**
     * 绑定已有账号到商户
     */
    void bindExistingAccount(Long merchantId, Long userId);

    /**
     * 解绑账号（仅清除merchantId关联，保留账号）
     */
    void unbindAccount(Long userId);

    /**
     * 重置商户账号密码
     * @return 新明文密码
     */
    String resetMerchantPassword(Long userId);

    /**
     * 启用/禁用商户账号
     */
    void toggleAccountStatus(Long userId, Integer status);
}
