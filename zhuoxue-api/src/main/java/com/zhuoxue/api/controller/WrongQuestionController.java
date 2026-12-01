package com.zhuoxue.api.controller;

import com.zhuoxue.api.common.PageResult;
import com.zhuoxue.api.common.R;
import com.zhuoxue.api.exception.BusinessException;
import com.zhuoxue.api.model.dto.*;
import com.zhuoxue.api.model.vo.WrongQuestionCreateVO;
import com.zhuoxue.api.model.vo.WrongQuestionDetailVO;
import com.zhuoxue.api.model.vo.TagVO;
import com.zhuoxue.api.model.vo.ReviewQuestionVO;
import com.zhuoxue.api.model.vo.WrongQuestionListVO;
import com.zhuoxue.api.service.ReviewQuestionService;
import com.zhuoxue.api.service.WrongQuestionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 错题管理控制器：提供错题的增删改查、标签绑定与复习相关接口。
 *
 * <p>路由前缀为 /api/wrong-questions，所有接口均需登录，
 * 服务端以当前登录用户为数据边界，只能读写本人的错题数据。</p>
 */
@Tag(name = "错题", description = "错题增删改查接口（需登录，仅能操作本人数据）")
@SecurityRequirement(name = "Authorization")
@RestController
@RequestMapping("/api/wrong-questions")
@RequiredArgsConstructor
public class WrongQuestionController {

    private final WrongQuestionService wrongQuestionService;

    private final ReviewQuestionService reviewQuestionService;

    /** 新增错题：用户只传题目内容（和可选的我的答案），知识点由 AI 分析判定 */
    @Operation(summary = "新增错题", description = "只需传题目内容与我的答案，知识点、学科、学段及 AI 分析结果由后端调用 AI 自动补全")
    @PostMapping
    public R<WrongQuestionCreateVO> createWrongQuestion(@RequestBody WrongQuestionCreateDTO wrongQuestionCreateDTO) {
        return R.ok(wrongQuestionService.createWrongQuestion(wrongQuestionCreateDTO));
    }

    /**
     * 分页查询错题。
     *
     * <p>WrongQuestionQuery 不加 @RequestBody：GET 请求的参数在 URL 上，
     * Spring 会按字段名自动绑定。</p>
     */
    @Operation(summary = "分页查询错题", description = "支持按学科、学段、知识点、掌握状态、题型、关键词筛选")
    @GetMapping
    public R<PageResult<WrongQuestionListVO>> getWrongQuestionPage(WrongQuestionQueryDTO wrongQuestionQueryDTO) {
        return R.ok(wrongQuestionService.getWrongQuestionPage(wrongQuestionQueryDTO));
    }

    /** 查询错题详情 */
    @Operation(summary = "查询错题详情")
    @GetMapping("/{id}")
    public R<WrongQuestionDetailVO> getWrongQuestionDetail(
            @Parameter(description = "错题 id", required = true) @PathVariable Long id) {
        return R.ok(wrongQuestionService.getWrongQuestionDetail(id));
    }

    /** 修改错题 */
    @Operation(summary = "修改错题", description = "传了才改，未传字段保持原值")
    @PutMapping("/{id}")
    public R<String> updateWrongQuestion(@Parameter(description = "错题 id", required = true) @PathVariable Long id,
                                         @RequestBody WrongQuestionUpdateDTO wrongQuestionUpdateDTO) {
        wrongQuestionService.updateWrongQuestion(id, wrongQuestionUpdateDTO);
        return R.ok("错题修改成功！");
    }

    /** 删除错题（逻辑删除） */
    @Operation(summary = "删除错题", description = "逻辑删除，仅能删除本人错题")
    @DeleteMapping("/{id}")
    public R<String> deleteWrongQuestion(@Parameter(description = "错题 id", required = true) @PathVariable Long id) {
        wrongQuestionService.deleteWrongQuestion(id);
        return R.ok("错题删除成功！");
    }

    /** 给错题打标签 */
    @Operation(summary = "给错题打标签", description = "仅能操作本人错题与本人标签")
    @PostMapping("/{id}/tags")
    public R<String> addTag(@Parameter(description = "错题 id", required = true) @PathVariable Long id,
                            @RequestBody QuestionTagDTO questionTagDTO) {
        wrongQuestionService.addTag(id, questionTagDTO.getTagId());
        return R.ok("打标签成功！");
    }

    /** 取消错题标签 */
    @Operation(summary = "取消错题标签")
    @DeleteMapping("/{id}/tags/{tagId}")
    public R<String> removeTag(@Parameter(description = "错题 id", required = true) @PathVariable Long id,
                               @Parameter(description = "标签 id", required = true) @PathVariable Long tagId) {
        wrongQuestionService.removeTag(id, tagId);
        return R.ok("已取消标签！");
    }

    /** 查询某道错题的标签列表 */
    @Operation(summary = "查询错题的标签列表")
    @GetMapping("/{id}/tags")
    public R<List<TagVO>> listTags(@Parameter(description = "错题 id", required = true) @PathVariable Long id) {
        return R.ok(wrongQuestionService.listTags(id));
    }

    /**
     * 提交一次错题复习反馈。
     *
     * <p>result 只能是 REMEMBER、VAGUE、FORGET 之一，服务端据此按间隔重复算法
     * 更新掌握状态、复习阶段与下次复习时间，并写入一条复习记录。</p>
     *
     * @param id                错题 id
     * @param reviewQuestionDTO 复习反馈（result 必填，remark 可选）
     * @return 本次复习后的掌握状态、复习阶段与下次复习时间
     * @throws BusinessException 反馈结果非法（400）或错题不存在、不属于当前用户（404）时抛出
     */
    @Operation(summary = "复习错题", description = "提交本次复习反馈，按间隔重复算法更新掌握状态与下次复习时间")
    @PostMapping("/{id}/review")
    public R<ReviewQuestionVO> reviewQuestion(@Parameter(description = "错题 id", required = true) @PathVariable Long id,
                                              @RequestBody ReviewQuestionDTO reviewQuestionDTO) {
        return R.ok(reviewQuestionService.review(id, reviewQuestionDTO));
    }

    /**
     * 分页查询今天需要复习的错题。
     *
     * <p>分页参数通过 URL 传递并自动绑定到 DTO；返回 nextReviewTime 已到期
     * 或从未安排复习的错题，按下次复习时间升序排列。</p>
     *
     * @param reviewTodayQueryDTO 分页参数（pageNum 默认 1，pageSize 默认 10 且最大 50）
     * @return 分页后的待复习错题列表
     */
    @Operation(summary = "查询今天该复习的错题", description = "返回 next_review_time 已到期或从未安排复习的错题，按到期时间升序")
    @GetMapping("/review/today")
    public R<PageResult<WrongQuestionListVO>> listTodayReview(ReviewTodayQueryDTO reviewTodayQueryDTO) {
        return R.ok(reviewQuestionService.listTodayReview(reviewTodayQueryDTO));
    }
}