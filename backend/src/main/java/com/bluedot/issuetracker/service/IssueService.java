package com.bluedot.issuetracker.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bluedot.issuetracker.common.BusinessException;
import com.bluedot.issuetracker.domain.entity.Customer;
import com.bluedot.issuetracker.domain.entity.Issue;
import com.bluedot.issuetracker.domain.entity.IssueRecord;
import com.bluedot.issuetracker.domain.enums.*;
import com.bluedot.issuetracker.dto.IssueDtos.*;
import com.bluedot.issuetracker.mapper.CustomerMapper;
import com.bluedot.issuetracker.mapper.IssueMapper;
import com.bluedot.issuetracker.mapper.IssueRecordMapper;
import com.bluedot.issuetracker.statemachine.IssueStateMachine;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class IssueService {

    private final IssueMapper issueMapper;
    private final IssueRecordMapper recordMapper;
    private final CustomerMapper customerMapper;
    private final IssueStateMachine stateMachine;

    public IssueService(IssueMapper issueMapper, IssueRecordMapper recordMapper,
                        CustomerMapper customerMapper, IssueStateMachine stateMachine) {
        this.issueMapper = issueMapper;
        this.recordMapper = recordMapper;
        this.customerMapper = customerMapper;
        this.stateMachine = stateMachine;
    }

    @Transactional(rollbackFor = Exception.class)
    public Issue createIssue(CreateIssueReq req, Long operatorId) {
        Customer customer = customerMapper.selectById(req.customerId());
        if (customer == null) {
            throw new BusinessException(404, "RESOURCE_NOT_FOUND", "关联客户不存在");
        }
        if (customer.getStatus() == CustomerStatus.DISABLED) {
            throw new BusinessException(400, "CUSTOMER_DISABLED", "已停用的客户不可新建工单");
        }
        Issue issue = new Issue();
        issue.setIssueNo("ISS-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + "-" + String.format("%04d", System.currentTimeMillis() % 10000));
        issue.setCustomerId(req.customerId());
        issue.setTitle(req.title().trim());
        issue.setDescription(req.description().trim());
        issue.setCategory(req.category());
        issue.setSeverity(req.severity());
        issue.setStatus(IssueStatus.OPEN);
        issue.setAssigneeId(req.assigneeId());
        issue.setVersion(0);
        issue.setCreatedBy(operatorId);
        issueMapper.insert(issue);

        appendRecord(issue.getId(), RecordType.CREATED, null, IssueStatus.OPEN.name(),
                "创建客户问题工单", operatorId);
        return issue;
    }

    @Transactional(rollbackFor = Exception.class)
    public Issue changeStatus(Long id, ChangeStatusReq req, Long operatorId) {
        Issue current = getRequiredIssue(id);
        Long effectiveAssignee = req.assigneeId() != null ? req.assigneeId() : current.getAssigneeId();
        String trimmedComment = req.comment() == null ? "" : req.comment().trim();

        stateMachine.validateTransition(current.getStatus(), req.targetStatus(), effectiveAssignee, trimmedComment);

        Issue update = new Issue();
        update.setId(id);
        update.setVersion(req.version());
        update.setStatus(req.targetStatus());
        update.setAssigneeId(effectiveAssignee);
        if (req.targetStatus() == IssueStatus.RESOLVED) {
            update.setResolvedAt(LocalDateTime.now());
        } else if (req.targetStatus() == IssueStatus.CLOSED) {
            update.setClosedAt(LocalDateTime.now());
        } else if (req.targetStatus() == IssueStatus.IN_PROGRESS) {
            update.setClosedAt(null);
        }

        int rows = issueMapper.updateById(update);
        if (rows == 0) {
            throw new BusinessException(409, "CONCURRENT_MODIFICATION", "工单状态已被更新，请刷新后重试");
        }
        appendRecord(id, RecordType.STATUS_CHANGE, current.getStatus().name(), req.targetStatus().name(),
                StringUtils.hasText(trimmedComment) ? trimmedComment : "状态变更", operatorId);
        return issueMapper.selectById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public Issue assignOwner(Long id, AssignReq req, Long operatorId) {
        Issue current = getRequiredIssue(id);
        if (current.getStatus() == IssueStatus.CLOSED) {
            throw new BusinessException(400, "INVALID_STATUS_TRANSITION", "已关闭工单不可直接修改负责人");
        }
        Issue update = new Issue();
        update.setId(id);
        update.setVersion(req.version());
        update.setAssigneeId(req.assigneeId());
        if (issueMapper.updateById(update) == 0) {
            throw new BusinessException(409, "CONCURRENT_MODIFICATION", "工单已被并发修改，请刷新重试");
        }
        appendRecord(id, RecordType.ASSIGNEE_CHANGE, String.valueOf(current.getAssigneeId()),
                String.valueOf(req.assigneeId()),
                StringUtils.hasText(req.comment()) ? req.comment().trim() : "指派负责人", operatorId);
        return issueMapper.selectById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public IssueRecord addComment(Long id, String content, Long operatorId) {
        getRequiredIssue(id);
        if (!StringUtils.hasText(content)) {
            throw new BusinessException(400, "VALIDATION_ERROR", "处理记录内容不能为空");
        }
        return appendRecord(id, RecordType.COMMENT, null, null, content.trim(), operatorId);
    }

    public Page<Issue> pageIssues(IssueQuery query) {
        if (query.startTime() != null && query.endTime() != null && query.startTime().isAfter(query.endTime())) {
            throw new BusinessException(400, "VALIDATION_ERROR", "开始时间不能晚于结束时间");
        }
        LambdaQueryWrapper<Issue> wrapper = new LambdaQueryWrapper<Issue>()
                .eq(query.customerId() != null, Issue::getCustomerId, query.customerId())
                .eq(query.category() != null, Issue::getCategory, query.category())
                .eq(query.severity() != null, Issue::getSeverity, query.severity())
                .eq(query.status() != null, Issue::getStatus, query.status())
                .eq(query.assigneeId() != null, Issue::getAssigneeId, query.assigneeId())
                .ge(query.startTime() != null, Issue::getCreatedAt, query.startTime())
                .le(query.endTime() != null, Issue::getCreatedAt, query.endTime())
                .orderByDesc(Issue::getCreatedAt);
        if (StringUtils.hasText(query.keyword())) {
            String escaped = escapeLike(query.keyword().trim());
            wrapper.apply("title LIKE CONCAT('%', {0}, '%') ESCAPE '\\\\'", escaped);
        }
        return issueMapper.selectPage(new Page<>(query.page(), query.size()), wrapper);
    }

    public IssueStatsResp getStats(Long customerId, Long assigneeId) {
        List<Issue> all = issueMapper.selectList(new LambdaQueryWrapper<Issue>()
                .select(Issue::getStatus, Issue::getSeverity)
                .eq(customerId != null, Issue::getCustomerId, customerId)
                .eq(assigneeId != null, Issue::getAssigneeId, assigneeId));
        Map<IssueStatus, Long> byStatus = new EnumMap<>(IssueStatus.class);
        for (IssueStatus s : IssueStatus.values()) byStatus.put(s, 0L);
        Map<IssueSeverity, Long> bySeverity = new EnumMap<>(IssueSeverity.class);
        for (IssueSeverity sev : IssueSeverity.values()) bySeverity.put(sev, 0L);

        for (Issue item : all) {
            byStatus.merge(item.getStatus(), 1L, Long::sum);
            bySeverity.merge(item.getSeverity(), 1L, Long::sum);
        }
        long total = all.size();
        long unclosed = total - byStatus.get(IssueStatus.CLOSED);
        return new IssueStatsResp(total, unclosed, byStatus, bySeverity);
    }

    public static String escapeLike(String raw) {
        return raw.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private Issue getRequiredIssue(Long id) {
        Issue issue = issueMapper.selectById(id);
        if (issue == null) {
            throw new BusinessException(404, "RESOURCE_NOT_FOUND", "工单不存在: " + id);
        }
        return issue;
    }

    private IssueRecord appendRecord(Long issueId, RecordType type, String from, String to, String content, Long op) {
        IssueRecord r = new IssueRecord();
        r.setIssueId(issueId);
        r.setRecordType(type);
        r.setFromValue(from);
        r.setToValue(to);
        r.setContent(content);
        r.setOperatorId(op);
        r.setCreatedAt(LocalDateTime.now());
        recordMapper.insert(r);
        return r;
    }
}
