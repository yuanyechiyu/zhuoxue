package com.zhuoxue.api.service;

import com.zhuoxue.api.common.PageResult;
import com.zhuoxue.api.exception.BusinessException;
import com.zhuoxue.api.model.dto.WrongQuestionCreateDTO;
import com.zhuoxue.api.model.dto.WrongQuestionQueryDTO;
import com.zhuoxue.api.model.dto.WrongQuestionUpdateDTO;
import com.zhuoxue.api.model.vo.TagVO;
import com.zhuoxue.api.model.vo.WrongQuestionCreateVO;
import com.zhuoxue.api.model.vo.WrongQuestionDetailVO;
import com.zhuoxue.api.model.vo.WrongQuestionListVO;

import java.util.List;

/**
 * 错题服务接口：负责错题的增删改查、标签绑定以及 AI 分析结果的落库。
 *
 * <p>所有方法都以当前登录用户为数据边界（用户 id 取自 UserContext），
 * 只能访问本人错题与本人标签。</p>
 */
public interface WrongQuestionService {

    /**
     * 创建错题。
     *
     * <p>前端只需提供题目内容与我的答案，服务端会调用 AI 服务自动补齐学科、学段、
     * 知识点、题型、难度、正确答案、错误原因与解析，并记录 AI 分析状态。</p>
     *
     * @param wrongQuestionCreateDTO 错题创建参数（content 必填，myAnswer 可选）
     * @return 新建错题的详情信息
     * @throws BusinessException 题目内容为空（400）或 AI 分析失败（500）时抛出
     */
    WrongQuestionCreateVO createWrongQuestion(WrongQuestionCreateDTO wrongQuestionCreateDTO);

    /**
     * 分页查询当前用户的错题。
     *
     * <p>支持按学科、学段、知识点、掌握状态、题型做等值筛选，按关键词对题目内容做模糊匹配；
     * orderBy 为 updateTime 时按更新时间倒序，为 nextReviewTime 时按下次复习时间升序，
     * 其余情况按创建时间倒序。pageSize 上限为 50。</p>
     *
     * @param wrongQuestionQueryDTO 查询与分页条件
     * @return 分页后的错题列表
     */
    PageResult<WrongQuestionListVO> getWrongQuestionPage(WrongQuestionQueryDTO wrongQuestionQueryDTO);

    /**
     * 查询错题详情，仅能查询本人错题。
     *
     * @param id 错题 id
     * @return 错题详情
     * @throws BusinessException 错题不存在或不属于当前用户（404）时抛出
     */
    WrongQuestionDetailVO getWrongQuestionDetail(Long id);

    /**
     * 修改错题。
     *
     * <p>只更新传入的字段，未传字段保持原值；至少需要传一个可修改字段，
     * 若传了 content 则不能为空白。</p>
     *
     * @param id                     错题 id
     * @param wrongQuestionUpdateDTO 待修改的字段
     * @throws BusinessException 错题不存在或不属于当前用户（404）、
     *                           内容为空白或没有任何可修改字段（400）时抛出
     */
    void updateWrongQuestion(Long id, WrongQuestionUpdateDTO wrongQuestionUpdateDTO);

    /**
     * 删除错题（逻辑删除），仅能删除本人错题。
     *
     * @param id 错题 id
     * @throws BusinessException 错题不存在或不属于当前用户（404）时抛出
     */
    void deleteWrongQuestion(Long id);

    /**
     * 给错题绑定标签。
     *
     * <p>先校验错题归属当前用户，再校验标签归属当前用户；若关联已存在则直接返回，保证幂等。</p>
     *
     * @param questionId 错题 id
     * @param tagId      标签 id
     * @throws BusinessException 标签 id 为空（400）、错题不存在（404）或标签不存在（404）时抛出
     */
    void addTag(Long questionId, Long tagId);

    /**
     * 取消错题上的某个标签。
     *
     * @param questionId 错题 id
     * @param tagId      标签 id
     * @throws BusinessException 错题不存在或不属于当前用户（404）、
     *                           该错题未绑定此标签（404）时抛出
     */
    void removeTag(Long questionId, Long tagId);

    /**
     * 查询某道错题已绑定的标签列表。
     *
     * <p>只会返回属于当前用户的标签，避免越权看到他人标签。</p>
     *
     * @param questionId 错题 id
     * @return 标签列表，没有绑定标签时返回空列表
     * @throws BusinessException 错题不存在或不属于当前用户（404）时抛出
     */
    List<TagVO> listTags(Long questionId);
}