package com.bluedot.issuetracker.statemachine;

import com.bluedot.issuetracker.common.BusinessException;
import com.bluedot.issuetracker.domain.enums.IssueStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

@Component
public class IssueStateMachine {

    private static final Map<IssueStatus, Set<IssueStatus>> ALLOWED = new EnumMap<>(IssueStatus.class);

    static {
        ALLOWED.put(IssueStatus.OPEN, EnumSet.of(IssueStatus.IN_PROGRESS));
        ALLOWED.put(IssueStatus.IN_PROGRESS, EnumSet.of(IssueStatus.RESOLVED));
        ALLOWED.put(IssueStatus.RESOLVED, EnumSet.of(IssueStatus.CLOSED, IssueStatus.IN_PROGRESS));
        ALLOWED.put(IssueStatus.CLOSED, EnumSet.of(IssueStatus.IN_PROGRESS));
    }

    public void validateTransition(IssueStatus from, IssueStatus to, Long effectiveAssigneeId, String comment) {
        Set<IssueStatus> targets = ALLOWED.getOrDefault(from, EnumSet.noneOf(IssueStatus.class));
        if (!targets.contains(to)) {
            throw new BusinessException(400, "INVALID_STATUS_TRANSITION",
                    "非法状态流转: " + from + " -> " + to);
        }
        if (to == IssueStatus.IN_PROGRESS && from == IssueStatus.OPEN && effectiveAssigneeId == null) {
            throw new BusinessException(400, "ASSIGNEE_REQUIRED", "开始处理前必须先指定问题负责人");
        }
        boolean requiresComment = (from == IssueStatus.IN_PROGRESS && to == IssueStatus.RESOLVED)
                || (from == IssueStatus.RESOLVED && to == IssueStatus.IN_PROGRESS)
                || (from == IssueStatus.CLOSED && to == IssueStatus.IN_PROGRESS);
        if (requiresComment && !StringUtils.hasText(comment)) {
            throw new BusinessException(400, "VALIDATION_ERROR", "当前状态变更必须填写非空说明");
        }
    }
}
