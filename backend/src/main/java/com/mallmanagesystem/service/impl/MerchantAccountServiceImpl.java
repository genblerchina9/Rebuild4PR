package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.dto.MerchantAccountCreateDTO;
import com.mallmanagesystem.entity.*;
import com.mallmanagesystem.mapper.MerchantInfoMapper;
import com.mallmanagesystem.mapper.MerchantRenovationMapper;
import com.mallmanagesystem.mapper.SysRoleMapper;
import com.mallmanagesystem.mapper.SysUserMapper;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.IMerchantAccountService;
import com.mallmanagesystem.service.IUserService;
import com.mallmanagesystem.vo.AccountItemVO;
import com.mallmanagesystem.vo.MerchantAccountVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 商户账号服务实现
 *
 * <p>合同生效时自动为商户创建系统账号，分配merchant角色和基础权限</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantAccountServiceImpl implements IMerchantAccountService {

    private final SysUserMapper sysUserMapper;
    private final MerchantInfoMapper merchantInfoMapper;
    private final MerchantRenovationMapper renovationMapper;
    private final SysRoleMapper sysRoleMapper;
    private final IUserService userService;
    private final PasswordEncoder passwordEncoder;
    private final NotificationHelper notificationHelper;

    private static final String MERCHANT_ROLE_KEY = "merchant";
    private static final String PASSWORD_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789";
    private static final AtomicInteger MCH_CODE_SEQ = new AtomicInteger(0);

    @Override
    @Transactional
    public SysUser provisionMerchantAccount(MerchantContract contract) {
        if (contract == null || contract.getMerchantId() == null) {
            log.warn("无法开户：合同或商户ID为空");
            return null;
        }

        // 1. 获取商户联系信息
        MerchantInfo merchantInfo = merchantInfoMapper.selectById(contract.getMerchantId());
        if (merchantInfo == null) {
            log.warn("无法开户：商户信息不存在, merchantId={}", contract.getMerchantId());
            return null;
        }

        String contactPhone = merchantInfo.getContactPhone();
        if (contactPhone == null || contactPhone.trim().isEmpty()) {
            log.warn("无法开户：商户联系电话为空, merchantId={}, merchantName={}",
                    contract.getMerchantId(), merchantInfo.getMerchantName());
            return null;
        }
        contactPhone = contactPhone.trim();

        // 2. 查询是否已有该手机号的用户
        LambdaQueryWrapper<SysUser> qw = new LambdaQueryWrapper<>();
        qw.eq(SysUser::getUsername, contactPhone)
                .eq(SysUser::getDeleted, 0);
        SysUser existingUser = sysUserMapper.selectOne(qw);

        if (existingUser != null) {
            // 已有用户
            if ("STAFF".equals(existingUser.getUserType())) {
                log.info("跳过开户：手机号 {} 已是商管员工账号, userId={}", contactPhone, existingUser.getId());
                return existingUser;
            }
            // 已是商户账号，确保merchant_id关联
            if (existingUser.getMerchantId() == null) {
                existingUser.setMerchantId(contract.getMerchantId());
                sysUserMapper.updateById(existingUser);
                log.info("补充商户关联：userId={}, merchantId={}", existingUser.getId(), contract.getMerchantId());
            }
            log.info("商户账号已存在，跳过创建：username={}, userId={}", contactPhone, existingUser.getId());
            return existingUser;
        }

        // 3. 创建新商户账号
        String rawPassword = generatePassword(8);
        SysUser newUser = new SysUser();
        newUser.setUsername(contactPhone);
        newUser.setPassword(passwordEncoder.encode(rawPassword));
        newUser.setRealname(merchantInfo.getContactPerson() != null ? merchantInfo.getContactPerson() : merchantInfo.getMerchantName());
        newUser.setPhone(contactPhone);
        newUser.setUserType("MERCHANT");
        newUser.setMerchantId(contract.getMerchantId());
        newUser.setStatus(1);
        newUser.setUserCode(generateMerchantUserCode());

        // 4. 查找merchant角色ID
        SysRole merchantRole = sysRoleMapper.selectRoleByKey(MERCHANT_ROLE_KEY);
        Long[] roleIds;
        if (merchantRole != null) {
            roleIds = new Long[]{merchantRole.getId()};
        } else {
            log.warn("merchant角色不存在，使用默认角色ID=100");
            roleIds = new Long[]{100L};
        }

        // 5. 创建用户并分配角色
        boolean created = userService.createUser(newUser, roleIds);
        if (!created) {
            log.error("创建商户账号失败：username={}", contactPhone);
            return null;
        }

        log.info("商户账号创建成功：username={}, userId={}, merchantId={}, merchantName={}",
                contactPhone, newUser.getId(), contract.getMerchantId(), merchantInfo.getMerchantName());

        // 6. 发送开户通知
        try {
            List<Long> userIds = new ArrayList<Long>();
            userIds.add(newUser.getId());
            notificationHelper.notifyUsers("MERCHANT_ACCOUNT_CREATED", userIds,
                    contract.getMerchantId(), contract.getContractNo());
        } catch (Exception e) {
            log.warn("发送开户通知失败", e);
        }

        return newUser;
    }

    @Override
    public boolean hasOpenedShop(Long merchantId) {
        if (merchantId == null) {
            return false;
        }
        LambdaQueryWrapper<MerchantRenovation> qw = new LambdaQueryWrapper<>();
        qw.eq(MerchantRenovation::getMerchantId, merchantId)
                .eq(MerchantRenovation::getStatus, "OPENED")
                .eq(MerchantRenovation::getDeleted, 0)
                .last("LIMIT 1");
        return renovationMapper.selectCount(qw) > 0;
    }

    @Override
    public Long getMerchantIdByUserId(Long userId) {
        if (userId == null) {
            return null;
        }
        SysUser user = sysUserMapper.selectById(userId);
        return user != null ? user.getMerchantId() : null;
    }

    @Override
    public List<Long> getUserIdsByMerchantId(Long merchantId) {
        if (merchantId == null) {
            return Collections.emptyList();
        }
        LambdaQueryWrapper<SysUser> qw = new LambdaQueryWrapper<>();
        qw.eq(SysUser::getMerchantId, merchantId)
                .eq(SysUser::getUserType, "MERCHANT")
                .eq(SysUser::getDeleted, 0)
                .select(SysUser::getId);
        List<SysUser> users = sysUserMapper.selectList(qw);
        List<Long> ids = new ArrayList<Long>();
        for (SysUser u : users) {
            ids.add(u.getId());
        }
        return ids;
    }

    /**
     * 生成随机密码（字母+数字，排除易混淆字符）
     */
    String generatePassword(int length) {
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(PASSWORD_CHARS.charAt(random.nextInt(PASSWORD_CHARS.length())));
        }
        return sb.toString();
    }

    // ==================== 商户账号管理 ====================

    @Override
    public Page<MerchantAccountVO> getMerchantAccountPage(int page, int size, String keyword, String merchantStatus) {
        // 1. 分页查询 merchant_info
        Page<MerchantInfo> merchantPage = new Page<>(page, size);
        LambdaQueryWrapper<MerchantInfo> qw = new LambdaQueryWrapper<>();
        qw.eq(MerchantInfo::getDeleted, 0);
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim();
            qw.and(w -> w.like(MerchantInfo::getMerchantName, kw)
                    .or().like(MerchantInfo::getMerchantCode, kw)
                    .or().like(MerchantInfo::getContactPhone, kw));
        }
        if (merchantStatus != null && !merchantStatus.trim().isEmpty()) {
            qw.eq(MerchantInfo::getMerchantStatus, merchantStatus.trim());
        }
        qw.orderByDesc(MerchantInfo::getCreateTime);
        merchantInfoMapper.selectPage(merchantPage, qw);

        // 2. 对每条商户查询关联账号
        List<MerchantAccountVO> voList = new ArrayList<MerchantAccountVO>();
        for (MerchantInfo mi : merchantPage.getRecords()) {
            MerchantAccountVO vo = new MerchantAccountVO();
            vo.setMerchantId(mi.getId());
            vo.setMerchantName(mi.getMerchantName());
            vo.setMerchantCode(mi.getMerchantCode());
            vo.setContactPerson(mi.getContactPerson());
            vo.setContactPhone(mi.getContactPhone());
            vo.setMerchantStatus(mi.getMerchantStatus());
            vo.setAccounts(queryAccountsByMerchantId(mi.getId()));
            voList.add(vo);
        }

        // 3. 组装分页结果
        Page<MerchantAccountVO> result = new Page<>(page, size, merchantPage.getTotal());
        result.setRecords(voList);
        return result;
    }

    private List<AccountItemVO> queryAccountsByMerchantId(Long merchantId) {
        LambdaQueryWrapper<SysUser> qw = new LambdaQueryWrapper<>();
        qw.eq(SysUser::getMerchantId, merchantId)
                .eq(SysUser::getDeleted, 0)
                .orderByAsc(SysUser::getCreateTime);
        List<SysUser> users = sysUserMapper.selectList(qw);
        List<AccountItemVO> items = new ArrayList<AccountItemVO>();
        for (SysUser u : users) {
            AccountItemVO item = new AccountItemVO();
            item.setUserId(u.getId());
            item.setUsername(u.getUsername());
            item.setRealname(u.getRealname());
            item.setPhone(u.getPhone());
            item.setStatus(u.getStatus());
            item.setCreateTime(u.getCreateTime());
            item.setLoginDate(u.getLoginDate());
            item.setUserType(u.getUserType());
            item.setWxBound(u.getWxOpenid() != null && !u.getWxOpenid().isEmpty());
            item.setWxNickname(u.getWxNickname());
            item.setWxAvatar(u.getWxAvatar());
            items.add(item);
        }
        return items;
    }

    @Override
    @Transactional
    public Map<String, String> createMerchantAccount(MerchantAccountCreateDTO dto) {
        // 校验商户存在
        MerchantInfo merchantInfo = merchantInfoMapper.selectById(dto.getMerchantId());
        if (merchantInfo == null) {
            throw new RuntimeException("商户不存在");
        }

        // 查找 merchant 角色
        SysRole merchantRole = sysRoleMapper.selectRoleByKey(MERCHANT_ROLE_KEY);
        Long merchantRoleId = merchantRole != null ? merchantRole.getId() : 100L;

        // 校验同一商户下手机号不重复
        checkPhoneDuplicateUnderMerchant(dto.getMerchantId(), dto.getPhone(), null);

        // 检查手机号是否已有账号
        LambdaQueryWrapper<SysUser> qw = new LambdaQueryWrapper<>();
        qw.eq(SysUser::getUsername, dto.getPhone())
                .eq(SysUser::getDeleted, 0);
        SysUser existing = sysUserMapper.selectOne(qw);

        if (existing != null) {
            // 已有账号：复用，绑定 merchantId + 叠加 merchant 角色
            if (existing.getMerchantId() != null) {
                throw new RuntimeException("该账号已绑定其他商户");
            }
            existing.setMerchantId(dto.getMerchantId());
            sysUserMapper.updateById(existing);

            // 叠加 merchant 角色（先检查是否已有，避免 INSERT 重复键导致事务回滚）
            List<Long> existingRoleIds = userService.getUserRoleIds(existing.getId());
            if (!existingRoleIds.contains(merchantRoleId)) {
                userService.assignUserRoles(existing.getId(), new Long[]{merchantRoleId});
            }

            log.info("复用已有账号绑定商户：username={}, userId={}, merchantId={}",
                    dto.getPhone(), existing.getId(), dto.getMerchantId());

            Map<String, String> result = new HashMap<String, String>();
            result.put("username", dto.getPhone());
            result.put("password", "");  // 已有账号不重置密码
            result.put("reused", "true");
            return result;
        }

        // 新建账号
        String rawPassword = generatePassword(8);

        SysUser newUser = new SysUser();
        newUser.setUsername(dto.getPhone());
        newUser.setPassword(passwordEncoder.encode(rawPassword));
        newUser.setRealname(dto.getRealname());
        newUser.setPhone(dto.getPhone());
        newUser.setUserType("MERCHANT");
        newUser.setMerchantId(dto.getMerchantId());
        newUser.setStatus(1);
        newUser.setRemark(dto.getRemark());
        newUser.setUserCode(generateMerchantUserCode());

        boolean created = userService.createUser(newUser, new Long[]{merchantRoleId});
        if (!created) {
            throw new RuntimeException("创建账号失败");
        }

        log.info("手动创建商户账号成功：username={}, merchantId={}, merchantName={}",
                dto.getPhone(), dto.getMerchantId(), merchantInfo.getMerchantName());

        Map<String, String> result = new HashMap<String, String>();
        result.put("username", dto.getPhone());
        result.put("password", rawPassword);
        result.put("reused", "false");
        return result;
    }

    @Override
    @Transactional
    public void bindExistingAccount(Long merchantId, Long userId) {
        // 校验商户存在
        MerchantInfo merchantInfo = merchantInfoMapper.selectById(merchantId);
        if (merchantInfo == null) {
            throw new RuntimeException("商户不存在");
        }

        // 校验用户存在
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null || user.getDeleted() != 0) {
            throw new RuntimeException("用户不存在");
        }

        // 检查是否已绑定商户
        if (user.getMerchantId() != null) {
            throw new RuntimeException("该账号已绑定其他商户");
        }

        // 校验同一商户下手机号不重复
        String phone = user.getPhone() != null ? user.getPhone() : user.getUsername();
        checkPhoneDuplicateUnderMerchant(merchantId, phone, userId);

        // 绑定 merchantId
        user.setMerchantId(merchantId);
        sysUserMapper.updateById(user);

        // 叠加 merchant 角色（先检查是否已有，避免 INSERT 重复键导致事务回滚）
        SysRole merchantRole = sysRoleMapper.selectRoleByKey(MERCHANT_ROLE_KEY);
        Long merchantRoleId = merchantRole != null ? merchantRole.getId() : 100L;
        List<Long> existingRoleIds = userService.getUserRoleIds(user.getId());
        if (!existingRoleIds.contains(merchantRoleId)) {
            userService.assignUserRoles(user.getId(), new Long[]{merchantRoleId});
        }

        log.info("绑定已有账号到商户：userId={}, username={}, merchantId={}, merchantName={}",
                userId, user.getUsername(), merchantId, merchantInfo.getMerchantName());
    }

    @Override
    @Transactional
    public void unbindAccount(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null || user.getDeleted() != 0) {
            throw new RuntimeException("账号不存在");
        }
        if (user.getMerchantId() == null) {
            throw new RuntimeException("该账号未绑定商户");
        }
        // 使用 UpdateWrapper 显式将 merchant_id 设为 NULL（updateById 不会更新 null 值）
        com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<SysUser> uw =
                new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<>();
        uw.eq("id", userId).set("merchant_id", null);
        sysUserMapper.update(null, uw);
        log.info("解绑商户账号：userId={}, username={}", userId, user.getUsername());
    }

    @Override
    @Transactional
    public String resetMerchantPassword(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null || user.getDeleted() != 0) {
            throw new RuntimeException("账号不存在");
        }
        String rawPassword = generatePassword(8);
        user.setPassword(passwordEncoder.encode(rawPassword));
        sysUserMapper.updateById(user);
        log.info("重置商户账号密码：userId={}, username={}", userId, user.getUsername());
        return rawPassword;
    }

    @Override
    @Transactional
    public void toggleAccountStatus(Long userId, Integer status) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null || user.getDeleted() != 0) {
            throw new RuntimeException("账号不存在");
        }
        user.setStatus(status);
        sysUserMapper.updateById(user);
        log.info("切换商户账号状态：userId={}, status={}", userId, status);
    }

    /**
     * 校验同一商户下手机号不重复
     * @param merchantId 商户ID
     * @param phone 手机号
     * @param excludeUserId 排除的用户ID（绑定已有账号时排除自身）
     */
    private void checkPhoneDuplicateUnderMerchant(Long merchantId, String phone, Long excludeUserId) {
        if (phone == null || phone.isEmpty()) {
            return;
        }
        LambdaQueryWrapper<SysUser> qw = new LambdaQueryWrapper<>();
        qw.eq(SysUser::getMerchantId, merchantId)
                .eq(SysUser::getDeleted, 0)
                .and(w -> w.eq(SysUser::getPhone, phone).or().eq(SysUser::getUsername, phone));
        if (excludeUserId != null) {
            qw.ne(SysUser::getId, excludeUserId);
        }
        Long count = sysUserMapper.selectCount(qw);
        if (count > 0) {
            throw new RuntimeException("该商户下已存在手机号为 " + phone + " 的账号，不允许重复绑定");
        }
    }

    private String generateMerchantUserCode() {
        int seq = MCH_CODE_SEQ.incrementAndGet() % 1000000;
        return "MCH" + String.format("%06d", seq);
    }
}
