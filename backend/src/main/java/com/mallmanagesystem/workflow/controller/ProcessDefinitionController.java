package com.mallmanagesystem.workflow.controller;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.workflow.dto.GraphDataUpdateDTO;
import com.mallmanagesystem.workflow.dto.ProcessDefinitionDTO;
import com.mallmanagesystem.workflow.entity.WfProcessDefinition;
import com.mallmanagesystem.workflow.service.IWfProcessDefinitionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 流程定义管理控制器
 *
 * @author system
 * @version 1.0.0
 */
@Slf4j
@RestController
@RequestMapping("/workflow/definition")
@RequiredArgsConstructor
@Validated
public class ProcessDefinitionController {

    private final IWfProcessDefinitionService processDefinitionService;

    /**
     * 分页查询流程定义列表
     */
    @GetMapping("/page")
    @PreAuthorize("hasAuthority('workflow:definition:list')")
    public Result<PageResult<WfProcessDefinition>> getProcessDefinitionPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String businessType) {
        try {
            PageResult<WfProcessDefinition> result = processDefinitionService.getProcessDefinitionPage(
                    page, size, keyword, businessType);
            return Result.success(result);
        } catch (Exception e) {
            log.error("分页查询流程定义列表失败", e);
            return Result.error("查询流程定义列表失败");
        }
    }

    /**
     * 获取所有启用的流程定义列表
     */
    @GetMapping("/list")
    @PreAuthorize("hasAuthority('workflow:definition:list')")
    public Result<List<WfProcessDefinition>> getAllActiveDefinitions() {
        try {
            List<WfProcessDefinition> definitions = processDefinitionService.getAllActiveDefinitions();
            return Result.success(definitions);
        } catch (Exception e) {
            log.error("获取所有启用的流程定义列表失败", e);
            return Result.error("获取流程定义列表失败");
        }
    }

    /**
     * 根据ID获取流程定义详情
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('workflow:definition:query')")
    public Result<WfProcessDefinition> getProcessDefinitionById(@PathVariable @NotNull Long id) {
        try {
            WfProcessDefinition definition = processDefinitionService.getProcessDefinitionById(id);
            return Result.success(definition);
        } catch (Exception e) {
            log.error("根据ID获取流程定义详情失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 根据业务类型获取流程定义列表
     */
    @GetMapping("/business-type/{businessType}")
    @PreAuthorize("hasAuthority('workflow:definition:list')")
    public Result<List<WfProcessDefinition>> getByBusinessType(@PathVariable String businessType) {
        try {
            List<WfProcessDefinition> definitions = processDefinitionService.getByBusinessType(businessType);
            return Result.success(definitions);
        } catch (Exception e) {
            log.error("根据业务类型获取流程定义列表失败, businessType: {}", businessType, e);
            return Result.error("获取流程定义列表失败");
        }
    }

    /**
     * 创建流程定义
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('workflow:definition:create')")
    public Result<Long> createProcessDefinition(@Valid @RequestBody ProcessDefinitionDTO dto) {
        try {
            Long id = processDefinitionService.createProcessDefinition(dto);
            return Result.success(id);
        } catch (Exception e) {
            log.error("创建流程定义失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新流程定义
     */
    @PutMapping("/update")
    @PreAuthorize("hasAuthority('workflow:definition:update')")
    public Result<Void> updateProcessDefinition(@Valid @RequestBody ProcessDefinitionDTO dto) {
        try {
            boolean result = processDefinitionService.updateProcessDefinition(dto);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新流程定义失败");
            }
        } catch (Exception e) {
            log.error("更新流程定义失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新流程图数据
     */
    @PutMapping("/graph")
    @PreAuthorize("hasAuthority('workflow:definition:update')")
    public Result<Void> updateGraphData(@Valid @RequestBody GraphDataUpdateDTO dto) {
        try {
            boolean result = processDefinitionService.updateGraphData(dto.getId(), dto.getGraphData());
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新流程图失败");
            }
        } catch (Exception e) {
            log.error("更新流程图失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除流程定义
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('workflow:definition:delete')")
    public Result<Void> deleteProcessDefinition(@PathVariable @NotNull Long id) {
        try {
            boolean result = processDefinitionService.deleteProcessDefinition(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除流程定义失败");
            }
        } catch (Exception e) {
            log.error("删除流程定义失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 部署流程定义
     */
    @PostMapping("/{id}/deploy")
    @PreAuthorize("hasAuthority('workflow:definition:deploy')")
    public Result<Void> deployProcessDefinition(@PathVariable @NotNull Long id) {
        try {
            boolean result = processDefinitionService.deployProcessDefinition(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("部署流程定义失败");
            }
        } catch (Exception e) {
            log.error("部署流程定义失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 取消发布流程定义
     */
    @PostMapping("/{id}/undeploy")
    @PreAuthorize("hasAuthority('workflow:definition:deploy')")
    public Result<Void> undeployProcessDefinition(@PathVariable @NotNull Long id) {
        try {
            boolean result = processDefinitionService.undeployProcessDefinition(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("取消发布流程定义失败");
            }
        } catch (Exception e) {
            log.error("取消发布流程定义失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新流程定义状态
     */
    @PutMapping("/{id}/status/{status}")
    @PreAuthorize("hasAuthority('workflow:definition:update')")
    public Result<Void> updateProcessDefinitionStatus(
            @PathVariable @NotNull Long id,
            @PathVariable @NotNull Integer status) {
        try {
            boolean result = processDefinitionService.updateProcessDefinitionStatus(id, status);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新流程定义状态失败");
            }
        } catch (Exception e) {
            log.error("更新流程定义状态失败, id: {}, status: {}", id, status, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 检查流程标识是否存在
     */
    @GetMapping("/check-key")
    @PreAuthorize("hasAuthority('workflow:definition:list')")
    public Result<Boolean> checkProcessKeyExists(
            @RequestParam String processKey,
            @RequestParam(required = false) Long excludeId) {
        try {
            boolean exists = processDefinitionService.checkProcessKeyExists(processKey, excludeId);
            return Result.success(!exists);
        } catch (Exception e) {
            log.error("检查流程标识是否存在失败, processKey: {}", processKey, e);
            return Result.error("检查流程标识失败");
        }
    }
}
