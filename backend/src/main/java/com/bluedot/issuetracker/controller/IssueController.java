package com.bluedot.issuetracker.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bluedot.issuetracker.common.ApiResponse;
import com.bluedot.issuetracker.domain.entity.Issue;
import com.bluedot.issuetracker.domain.entity.IssueRecord;
import com.bluedot.issuetracker.dto.IssueDtos.*;
import com.bluedot.issuetracker.mapper.IssueMapper;
import com.bluedot.issuetracker.mapper.IssueRecordMapper;
import com.bluedot.issuetracker.service.IssueService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/issues")
public class IssueController {

    private final IssueService issueService;
    private final IssueMapper issueMapper;
    private final IssueRecordMapper recordMapper;

    public IssueController(IssueService issueService, IssueMapper issueMapper, IssueRecordMapper recordMapper) {
        this.issueService = issueService;
        this.issueMapper = issueMapper;
        this.recordMapper = recordMapper;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Issue> create(@Valid @RequestBody CreateIssueReq req,
                                     @RequestHeader(value = "X-Operator-Id", defaultValue = "1") Long opId) {
        return ApiResponse.ok(issueService.createIssue(req, opId));
    }

    @GetMapping
    public ApiResponse<Page<Issue>> page(IssueQuery query) {
        return ApiResponse.ok(issueService.pageIssues(query));
    }

    @GetMapping("/{id}")
    public ApiResponse<Issue> detail(@PathVariable Long id) {
        return ApiResponse.ok(issueMapper.selectById(id));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<Issue> changeStatus(@PathVariable Long id,
                                           @Valid @RequestBody ChangeStatusReq req,
                                           @RequestHeader(value = "X-Operator-Id", defaultValue = "1") Long opId) {
        return ApiResponse.ok(issueService.changeStatus(id, req, opId));
    }

    @PatchMapping("/{id}/assignee")
    public ApiResponse<Issue> assign(@PathVariable Long id,
                                     @Valid @RequestBody AssignReq req,
                                     @RequestHeader(value = "X-Operator-Id", defaultValue = "1") Long opId) {
        return ApiResponse.ok(issueService.assignOwner(id, req, opId));
    }

    @GetMapping("/{id}/records")
    public ApiResponse<List<IssueRecord>> records(@PathVariable Long id) {
        return ApiResponse.ok(recordMapper.selectList(new LambdaQueryWrapper<IssueRecord>()
                .eq(IssueRecord::getIssueId, id)
                .orderByAsc(IssueRecord::getCreatedAt)));
    }

    @PostMapping("/{id}/records")
    public ApiResponse<IssueRecord> addRecord(@PathVariable Long id,
                                              @RequestBody CommentReq req,
                                              @RequestHeader(value = "X-Operator-Id", defaultValue = "1") Long opId) {
        return ApiResponse.ok(issueService.addComment(id, req.content(), opId));
    }

    @GetMapping("/stats")
    public ApiResponse<IssueStatsResp> stats(@RequestParam(required = false) Long customerId,
                                             @RequestParam(required = false) Long assigneeId) {
        return ApiResponse.ok(issueService.getStats(customerId, assigneeId));
    }
}
