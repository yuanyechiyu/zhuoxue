package com.zhuoxue.api.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zhuoxue.api.common.PageResult;
import com.zhuoxue.api.exception.BusinessException;
import com.zhuoxue.api.mapper.ReviewRecordMapper;
import com.zhuoxue.api.mapper.WrongQuestionMapper;
import com.zhuoxue.api.model.dto.ReviewQuestionDTO;
import com.zhuoxue.api.model.dto.ReviewTodayQueryDTO;
import com.zhuoxue.api.model.entity.ReviewRecord;
import com.zhuoxue.api.model.entity.WrongQuestion;
import com.zhuoxue.api.model.vo.ReviewQuestionVO;
import com.zhuoxue.api.model.vo.WrongQuestionListVO;
import com.zhuoxue.api.security.UserContext;
import com.zhuoxue.api.service.ReviewQuestionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewQuestionServiceImpl implements ReviewQuestionService {

    /** 间隔重复各档位对应的间隔天数：第 0 档 1 天，第 1 档 2 天，依次递增 */
    private static final int[] REVIEW_INTERVALS = {1, 2, 4, 7, 15, 30};

    /** 允许的复习反馈，防止前端传脏数据 */
    private static final Set<String> RESULTS = Set.of("REMEMBER", "VAGUE", "FORGET");

    private final WrongQuestionMapper wrongQuestionMapper;

    private final ReviewRecordMapper reviewRecordMapper;


    @Override
    @Transactional
    public ReviewQuestionVO review(Long questionId, ReviewQuestionDTO reviewQuestionDTO) {
        // 当前登录用户 id：后续查询与更新都用它做归属过滤
        Long userId = UserContext.getUserId();
        String result = reviewQuestionDTO.getResult();
        if (result == null || !RESULTS.contains(result)) {
            throw new BusinessException(400, "复习结果只能是 REMEMBER / VAGUE / FORGET");
        }

        // 同时用 id 和 userId 查询：别人的错题在结果上等价于「不存在」，避免越权访问
        WrongQuestion wrongQuestion = wrongQuestionMapper.selectOne(new LambdaQueryWrapper<WrongQuestion>()
                .eq(WrongQuestion::getUserId, userId)
                .eq(WrongQuestion::getId, questionId));
        if (wrongQuestion == null) {
            throw new BusinessException(404, "错题不存在");
        }

        String masteryBefore = wrongQuestion.getMasteryStatus();
        // 新录入或历史数据的复习相关字段可能为 null，统一兜底为 0，避免自动拆箱抛空指针
        int reviewStage = wrongQuestion.getReviewStage() == null ? 0 : wrongQuestion.getReviewStage();
        int streak = wrongQuestion.getStreak() == null ? 0 : wrongQuestion.getStreak();
        int reviewCount = wrongQuestion.getReviewCount() == null ? 0 : wrongQuestion.getReviewCount();
        int correctCount = wrongQuestion.getCorrectCount() == null ? 0 : wrongQuestion.getCorrectCount();
        int wrongCount = wrongQuestion.getWrongCount() == null ? 0 : wrongQuestion.getWrongCount();

        String masteryAfter;
        int intervalDays;
        switch (result) {
            case "REMEMBER" -> {
                // 记住了：连续次数与正确次数 +1，档位前进一档（封顶最后一档）
                streak++;
                correctCount++;
                reviewStage = Math.min(reviewStage + 1, REVIEW_INTERVALS.length - 1);
                // 连续记住 2 次才判定为已掌握，只记住一次仍视为「模糊」
                masteryAfter = streak >= 2 ? "MASTERED" : "VAGUE";
                // 按新档位取复习间隔，档位越高间隔越长
                intervalDays = REVIEW_INTERVALS[reviewStage];
            }
            case "VAGUE" -> {
                // 模糊：连续记住中断，错误次数 +1，档位回退一档，固定 1 天后再次复习
                streak = 0;
                wrongCount++;
                reviewStage = Math.max(reviewStage - 1, 0);
                masteryAfter = "VAGUE";
                intervalDays = 1;
            }
            default -> {
                // 遗忘（FORGET）：连续次数与档位全部清零，1 天后从最短间隔重新开始
                streak = 0;
                wrongCount++;
                reviewStage = 0;
                masteryAfter = "UNMASTERED";
                intervalDays = 1;
            }
        }
        // 复习总次数与结果无关，每次提交都累加，用于统计复习投入
        reviewCount++;
        LocalDateTime now = LocalDateTime.now();
        // 下次复习时间 = 当前时间 + 本次间隔天数
        LocalDateTime nextReviewTime = now.plusDays(intervalDays);

        // 更新条件再次带上 userId，避免并发或越权场景下改到别人的错题
        LambdaUpdateWrapper<WrongQuestion> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(WrongQuestion::getUserId, userId)
                .eq(WrongQuestion::getId, questionId)
                .set(WrongQuestion::getMasteryStatus, masteryAfter)
                .set(WrongQuestion::getReviewStage, reviewStage)
                .set(WrongQuestion::getStreak, streak)
                .set(WrongQuestion::getReviewCount, reviewCount)
                .set(WrongQuestion::getCorrectCount, correctCount)
                .set(WrongQuestion::getWrongCount, wrongCount)
                .set(WrongQuestion::getLastReviewTime, now)
                .set(WrongQuestion::getNextReviewTime, nextReviewTime);
        wrongQuestionMapper.update(null, updateWrapper);

        // 复习记录用于历史追溯与复习统计，与上面的错题状态更新同属一个事务
        ReviewRecord reviewRecord = new ReviewRecord();
        reviewRecord.setUserId(userId);
        reviewRecord.setQuestionId(questionId);
        reviewRecord.setResult(result);
        reviewRecord.setMasteryBefore(masteryBefore);
        reviewRecord.setMasteryAfter(masteryAfter);
        reviewRecord.setRemark(reviewQuestionDTO.getRemark());
        reviewRecord.setReviewTime(now);
        reviewRecord.setNextReviewTime(nextReviewTime);
        reviewRecordMapper.insert(reviewRecord);
        log.info("错题复习完成, userId={}, questionId={}, result={}, mastery={} -> {}, reviewStage={}, nextReviewTime={}",
                userId, questionId, result, masteryBefore, masteryAfter, reviewStage, nextReviewTime);

        ReviewQuestionVO vo = new ReviewQuestionVO();
        vo.setQuestionId(questionId);
        vo.setResult(result);
        vo.setMasteryBefore(masteryBefore);
        vo.setMasteryAfter(masteryAfter);
        vo.setReviewStage(reviewStage);
        vo.setStreak(streak);
        vo.setReviewCount(reviewCount);
        vo.setIntervalDays(intervalDays);
        vo.setLastReviewTime(now);
        vo.setNextReviewTime(nextReviewTime);
        return vo;
    }

    /**
     * 查询今天该复习的错题。
     * 到期条件：next_review_time 为空（新录入、从未安排复习）或 <= 当前时间。
     * 已逻辑删除的错题由 MyBatis-Plus 自动过滤。
     */
    @Override
    public PageResult<WrongQuestionListVO> listTodayReview(ReviewTodayQueryDTO reviewTodayQueryDTO) {
        Long userId = UserContext.getUserId();
        // 页码兜底为 1；每页条数默认 10，并设置 50 条上限，防止一次拉取过多数据
        long pageNum = reviewTodayQueryDTO.getPageNum() == null || reviewTodayQueryDTO.getPageNum() < 1
                ? 1 : reviewTodayQueryDTO.getPageNum();
        long pageSize = reviewTodayQueryDTO.getPageSize() == null || reviewTodayQueryDTO.getPageSize() < 1
                ? 10 : Math.min(reviewTodayQueryDTO.getPageSize(), 50);

        LambdaQueryWrapper<WrongQuestion> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(WrongQuestion::getUserId, userId)
                // 到期条件：从未安排复习（next_review_time 为 null）或已到期
                .and(wrapper -> wrapper.isNull(WrongQuestion::getNextReviewTime)
                        .or()
                        .le(WrongQuestion::getNextReviewTime, LocalDateTime.now()))
                // 越早到期的越靠前，优先复习
                .orderByAsc(WrongQuestion::getNextReviewTime);

        Page<WrongQuestion> page = wrongQuestionMapper.selectPage(new Page<>(pageNum, pageSize), queryWrapper);
        List<WrongQuestionListVO> records = page.getRecords().stream()
                .map(wrongQuestion -> {
                    WrongQuestionListVO vo = new WrongQuestionListVO();
                    BeanUtils.copyProperties(wrongQuestion, vo);
                    return vo;
                })
                .toList();
        return PageResult.of(records, page.getTotal(), pageNum, pageSize);
    }
}
