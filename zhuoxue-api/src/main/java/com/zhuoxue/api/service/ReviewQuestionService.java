package com.zhuoxue.api.service;

import com.zhuoxue.api.common.PageResult;
import com.zhuoxue.api.model.dto.ReviewQuestionDTO;
import com.zhuoxue.api.model.dto.ReviewTodayQueryDTO;
import com.zhuoxue.api.model.vo.ReviewQuestionVO;
import com.zhuoxue.api.model.vo.WrongQuestionListVO;

/**
 * 复习服务接口：负责错题的复习反馈处理与「今日待复习」查询。
 *
 * <p>所有方法都以当前登录用户为数据边界（用户 id 取自 UserContext），
 * 只能操作本人错题；复习反馈会驱动间隔重复算法更新掌握状态与复习计划。</p>
 */
public interface ReviewQuestionService {

    /**
     * 提交一次复习反馈，并根据反馈结果更新错题的掌握情况。
     *
     * <p>服务端会调整复习阶段、连续记住次数、正确/错误计数与下次复习时间，
     * 同时写入一条复习记录，便于后续统计与回溯。</p>
     *
     * @param questionId        错题 id
     * @param reviewQuestionDTO 复习反馈，result 只能为 REMEMBER、VAGUE、FORGET
     * @return 本次复习后的掌握状态、复习阶段与下次复习时间
     * @throws BusinessException 反馈结果非法（400）或错题不存在、不属于当前用户（404）时抛出
     */
    ReviewQuestionVO review(Long questionId, ReviewQuestionDTO reviewQuestionDTO);

    /**
     * 分页查询当前用户今天需要复习的错题。
     *
     * <p>筛选 nextReviewTime 为空（从未安排过复习）或已到期的错题，按到期时间升序返回；
     * 分页参数缺省时 pageNum 为 1、pageSize 为 10，pageSize 上限为 50。</p>
     *
     * @param reviewTodayQueryDTO 分页参数
     * @return 分页后的待复习错题列表
     */
    PageResult<WrongQuestionListVO> listTodayReview(ReviewTodayQueryDTO reviewTodayQueryDTO);
}
