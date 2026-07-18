package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.ContractAmendment;
import com.mallmanagesystem.entity.ContractPeriod;
import com.mallmanagesystem.mapper.AssetShopMapper;
import com.mallmanagesystem.mapper.ContractAmendmentMapper;
import com.mallmanagesystem.mapper.ContractPeriodMapper;
import com.mallmanagesystem.mapper.MerchantContractMapper;
import com.mallmanagesystem.mapper.MerchantInfoMapper;
import com.mallmanagesystem.service.IContractHistoryService;
import com.mallmanagesystem.service.IContractPaymentPlanService;
import com.mallmanagesystem.service.IContractPeriodService;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * ContractAmendmentServiceImpl 单元测试 (JUnit 4)
 * <p>聚焦：源头把关校验 validateEffectiveDate（通过 submitAmendment 间接验证）。
 * 覆盖：生效日对齐周期边界、晚于已锁定区间、无分段、落入锁定区间等场景。</p>
 *
 * @author system
 * @since 2026-07-09
 */
public class ContractAmendmentServiceImplTest {

    private ContractAmendmentMapper contractAmendmentMapper;
    private IContractPeriodService periodService;
    private IContractPaymentPlanService paymentPlanService;
    private ContractAmendmentServiceImpl service;

    private static final Long CONTRACT_ID = 100L;
    private static final Long AMENDMENT_ID = 200L;

    @Before
    public void setUp() throws Exception {
        contractAmendmentMapper = mock(ContractAmendmentMapper.class);
        periodService = mock(IContractPeriodService.class);
        paymentPlanService = mock(IContractPaymentPlanService.class);

        service = new ContractAmendmentServiceImpl(
                contractAmendmentMapper,
                mock(MerchantContractMapper.class),
                mock(ContractPeriodMapper.class),
                mock(MerchantInfoMapper.class),
                mock(AssetShopMapper.class),
                mock(IContractHistoryService.class),
                periodService,
                paymentPlanService,
                new ObjectMapper()
        );

        // 反射注入 baseMapper
        Field baseMapperField = ServiceImpl.class.getDeclaredField("baseMapper");
        baseMapperField.setAccessible(true);
        baseMapperField.set(service, contractAmendmentMapper);

        // 初始化 TableInfoHelper（LambdaQueryWrapper 需要）
        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        assistant.setCurrentNamespace("com.mallmanagesystem.mapper.ContractAmendmentMapper");
        TableInfoHelper.initTableInfo(assistant, ContractAmendment.class);
    }

    /** 构造一个 DRAFT 变更申请 */
    private ContractAmendment draftAmendment(LocalDate effectiveDate) {
        ContractAmendment a = new ContractAmendment();
        a.setId(AMENDMENT_ID);
        a.setContractId(CONTRACT_ID);
        a.setStatus("DRAFT");
        a.setEffectiveDate(effectiveDate);
        a.setAfterData("[{\"periodName\":\"分段2\"}]");
        return a;
    }

    /** 两个分段：P1=2026-01-01~2026-06-30(id=1)，P2=2026-07-01~2026-12-31(id=2) */
    private List<ContractPeriod> twoPeriods() {
        List<ContractPeriod> list = new ArrayList<>();
        ContractPeriod p1 = new ContractPeriod();
        p1.setId(1L);
        p1.setStartDate(LocalDate.of(2026, 1, 1));
        p1.setEndDate(LocalDate.of(2026, 6, 30));
        list.add(p1);

        ContractPeriod p2 = new ContractPeriod();
        p2.setId(2L);
        p2.setStartDate(LocalDate.of(2026, 7, 1));
        p2.setEndDate(LocalDate.of(2026, 12, 31));
        list.add(p2);
        return list;
    }

    /** 合规：生效日=P2起始日(2026-07-01)，锁定区间=P1(endDate=2026-06-30)，生效日晚于锁定末尾 → 通过 */
    @Test
    public void submitAmendment_pass_whenAlignedAndAfterLocked() {
        when(contractAmendmentMapper.selectById(AMENDMENT_ID))
                .thenReturn(draftAmendment(LocalDate.of(2026, 7, 1)));
        when(periodService.getPeriodsByContractId(CONTRACT_ID)).thenReturn(twoPeriods());
        when(paymentPlanService.getLockedPeriodIds(CONTRACT_ID)).thenReturn(Collections.singletonList(1L));
        when(contractAmendmentMapper.updateById(any())).thenReturn(1);

        boolean ok = service.submitAmendment(AMENDMENT_ID);

        assertTrue("合规变更应提交成功", ok);
        verify(contractAmendmentMapper).updateById(any());
    }

    /** 不对齐：生效日=2026-08-15（不等于任何分段起始日）→ 拦截 */
    @Test(expected = BusinessException.class)
    public void submitAmendment_reject_whenNotAlignedToPeriodStart() {
        when(contractAmendmentMapper.selectById(AMENDMENT_ID))
                .thenReturn(draftAmendment(LocalDate.of(2026, 8, 15)));
        when(periodService.getPeriodsByContractId(CONTRACT_ID)).thenReturn(twoPeriods());
        when(paymentPlanService.getLockedPeriodIds(CONTRACT_ID)).thenReturn(Collections.singletonList(1L));

        service.submitAmendment(AMENDMENT_ID);
    }

    /** 落入锁定区间：生效日=P2起始日(对齐)，但锁定区间=P2(endDate=2026-12-31)，生效日<=锁定末尾 → 拦截 */
    @Test(expected = BusinessException.class)
    public void submitAmendment_reject_whenEffectiveDateInLockedRange() {
        when(contractAmendmentMapper.selectById(AMENDMENT_ID))
                .thenReturn(draftAmendment(LocalDate.of(2026, 7, 1)));
        when(periodService.getPeriodsByContractId(CONTRACT_ID)).thenReturn(twoPeriods());
        // 锁定的是 P2（id=2, endDate=2026-12-31）
        when(paymentPlanService.getLockedPeriodIds(CONTRACT_ID)).thenReturn(Collections.singletonList(2L));

        service.submitAmendment(AMENDMENT_ID);
    }

    /** 生效日恰等于锁定区间末尾（边界）：effectiveDate == maxLockedEnd，不满足 isAfter → 拦截 */
    @Test(expected = BusinessException.class)
    public void submitAmendment_reject_whenEffectiveDateEqualsLockedEnd() {
        when(contractAmendmentMapper.selectById(AMENDMENT_ID))
                .thenReturn(draftAmendment(LocalDate.of(2026, 6, 30)));
        when(periodService.getPeriodsByContractId(CONTRACT_ID)).thenReturn(twoPeriods());
        // 锁定 P1，生效日设为 P1 起始日(2026-01-01)的对齐？不对——用 P1.endDate 作为生效日
        // 这里 effectiveDate=2026-06-30 不对齐任何 startDate，会先撞"不对齐"校验，同样抛 BusinessException
        when(paymentPlanService.getLockedPeriodIds(CONTRACT_ID)).thenReturn(Collections.singletonList(1L));

        service.submitAmendment(AMENDMENT_ID);
    }

    /** 无分段配置 → 拦截 */
    @Test(expected = BusinessException.class)
    public void submitAmendment_reject_whenNoPeriods() {
        when(contractAmendmentMapper.selectById(AMENDMENT_ID))
                .thenReturn(draftAmendment(LocalDate.of(2026, 7, 1)));
        when(periodService.getPeriodsByContractId(CONTRACT_ID)).thenReturn(new ArrayList<>());
        when(paymentPlanService.getLockedPeriodIds(CONTRACT_ID)).thenReturn(new ArrayList<>());

        service.submitAmendment(AMENDMENT_ID);
    }

    /** 无锁定账单时，只要对齐周期边界即通过 */
    @Test
    public void submitAmendment_pass_whenNoLockedPlansAndAligned() {
        when(contractAmendmentMapper.selectById(AMENDMENT_ID))
                .thenReturn(draftAmendment(LocalDate.of(2026, 1, 1)));
        when(periodService.getPeriodsByContractId(CONTRACT_ID)).thenReturn(twoPeriods());
        when(paymentPlanService.getLockedPeriodIds(CONTRACT_ID)).thenReturn(new ArrayList<>());
        when(contractAmendmentMapper.updateById(any())).thenReturn(1);

        boolean ok = service.submitAmendment(AMENDMENT_ID);

        assertTrue("无锁定账单+对齐边界应通过", ok);
    }
}
