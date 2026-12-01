package com.zhuoxue.api.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zhuoxue.api.common.PageResult;
import com.zhuoxue.api.exception.BusinessException;
import com.zhuoxue.api.mapper.KnowledgeNodeMapper;
import com.zhuoxue.api.mapper.QuestionTagMapper;
import com.zhuoxue.api.mapper.TagMapper;
import com.zhuoxue.api.mapper.UserMapper;
import com.zhuoxue.api.mapper.WrongQuestionMapper;
import com.zhuoxue.api.model.ai.AiAnalyzeRequest;
import com.zhuoxue.api.model.ai.AiAnalyzeResponse;
import com.zhuoxue.api.model.dto.WrongQuestionCreateDTO;
import com.zhuoxue.api.model.dto.WrongQuestionQueryDTO;
import com.zhuoxue.api.model.dto.WrongQuestionUpdateDTO;
import com.zhuoxue.api.model.entity.KnowledgeNode;
import com.zhuoxue.api.model.entity.QuestionTag;
import com.zhuoxue.api.model.entity.Tag;
import com.zhuoxue.api.model.entity.User;
import com.zhuoxue.api.model.entity.WrongQuestion;
import com.zhuoxue.api.model.vo.TagVO;
import com.zhuoxue.api.model.vo.WrongQuestionCreateVO;
import com.zhuoxue.api.model.vo.WrongQuestionDetailVO;
import com.zhuoxue.api.model.vo.WrongQuestionListVO;
import com.zhuoxue.api.security.UserContext;
import com.zhuoxue.api.service.AiService;
import com.zhuoxue.api.service.WrongQuestionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 错题服务的具体实现。
 *
 * <p>覆盖错题的创建、分页查询、详情、修改、删除以及标签绑定。创建错题时会同步调用 AI 分析服务，
 * 由 AI 补全知识点、题型、正确答案与解析；其余写操作前都会校验错题归属当前用户。</p>
 *
 * <p>关键依赖：{@link WrongQuestionMapper} 操作错题主表，{@link KnowledgeNodeMapper} 按 AI 结果
 * 匹配三级知识点，{@link AiService} 做题目分析，{@link TagMapper} 与
 * {@link QuestionTagMapper} 维护标签及其关联。</p>
 *
 * <p>错题表使用 @TableLogic 逻辑删除。本类未声明事务注解；创建流程中 AI 调用失败会抛出
 * BusinessException 并终止后续入库，AI 分析本身不走本地降级逻辑。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WrongQuestionServiceImpl implements WrongQuestionService {

    private final WrongQuestionMapper wrongQuestionMapper;

    private final UserMapper userMapper;

    private final KnowledgeNodeMapper knowledgeNodeMapper;

    private final AiService aiService;

    private final TagMapper tagMapper;

    private final QuestionTagMapper questionTagMapper;

/**
 * 创建错题记录
 * @param wrongQuestionCreateDTO 包含错题创建信息的DTO对象
 * @return WrongQuestionCreateVO 包含新增错题信息的VO对象
 */
    @Override
    public WrongQuestionCreateVO createWrongQuestion(WrongQuestionCreateDTO wrongQuestionCreateDTO) {
        // 获取当前用户ID
        Long userId = UserContext.getUserId();
        // 以当前登录用户作为错题归属，后续查询和校验都依赖它做数据隔离
        // 检查题目内容是否为空，如果为空则抛出业务异常
        if (!StringUtils.hasText(wrongQuestionCreateDTO.getContent())) {
            throw new BusinessException(400,"题目内容不能为空");
        }

        // 短信自动注册的账号可能还没有学段，此时无法限定分析范围，先引导用户补全
        User user = userMapper.selectById(userId);
        if (!StringUtils.hasText(user.getStage())) {
            throw new BusinessException(400, "请先选择学段后再分析题目");
        }

        // 创建错题实体对象
        WrongQuestion wrongQuestion = new WrongQuestion();
        // 设置用户ID
        wrongQuestion.setUserId(userId);
        // 设置题目内容
        wrongQuestion.setContent(wrongQuestionCreateDTO.getContent());
        // 设置用户答案
        wrongQuestion.setMyAnswer(wrongQuestionCreateDTO.getMyAnswer());


        AiAnalyzeRequest request = new AiAnalyzeRequest();

        if (wrongQuestionCreateDTO.getKnowledgeNodeId() != null) {
            KnowledgeNode node = knowledgeNodeMapper.selectById(wrongQuestionCreateDTO.getKnowledgeNodeId());
            if (node == null || (!node.getUserId().equals(userId) && node.getUserId() != 0)) {
                throw new BusinessException(400,"知识点ID无效");
            }
            wrongQuestion.setKnowledgeNodeId(wrongQuestionCreateDTO.getKnowledgeNodeId());
            KnowledgeNode chap = knowledgeNodeMapper.selectById(node.getParentId());
            request.setSubject(node.getSubject());
            request.setChapter(chap.getName());
            request.setKnowledgePoint(node.getName());
        }

        // 构造AI分析请求
        request.setUserId(userId);
        request.setQuestionType(wrongQuestionCreateDTO.getQuestionType());
        request.setSubject(wrongQuestionCreateDTO.getSubject());
        request.setCorrectAnswer(wrongQuestionCreateDTO.getCorrectAnswer());
        request.setErrorReason(wrongQuestionCreateDTO.getErrorReason());
        request.setContent(wrongQuestionCreateDTO.getContent());
        request.setMyAnswer(wrongQuestionCreateDTO.getMyAnswer());
        request.setStage(user.getStage());

        AiAnalyzeResponse response;
        try {
            response = aiService.analyze(request);
        } catch (Exception e) {
            // AI 属于外部依赖：异常在本地兜底，标记 FAILED 并转换成统一的业务异常
            wrongQuestion.setAiStatus("FAILED");
            log.error("AI分析失败, userId={}", userId, e);
            throw new BusinessException(500,"AI分析失败");
        }
        // 上游返回空响应体同样按分析失败处理，避免后续取值出现空指针
        if (response == null) {
            wrongQuestion.setAiStatus("FAILED");
            log.error("AI分析返回为空, userId={}", userId);
            throw new BusinessException(500,"AI分析失败");
        }
        // 按「学段 + 学科 + 知识点名称 + 第 3 级」定位叶子知识点，level=3 表示最细粒度
        // 学段以用户当前学段为准，避免 AI 返回其他学段导致匹配到跨阶段知识点

        LambdaQueryWrapper<KnowledgeNode> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(KnowledgeNode::getStage, user.getStage())
                    .eq(KnowledgeNode::getSubject, response.getSubject())
                    .eq(KnowledgeNode::getName, response.getKnowledgePoint())
                    .eq(KnowledgeNode::getLevel,3);
        KnowledgeNode knowledgeNode = knowledgeNodeMapper.selectOne(queryWrapper);
        if (knowledgeNode == null) {
            log.warn("未匹配到知识点, userId={}, stage={}, subject={}, knowledgePoint={}",
                    userId, response.getStage(), response.getSubject(), response.getKnowledgePoint());
            throw new BusinessException(500,"未匹配到知识点");
        }
        wrongQuestion.setKnowledgeNodeId(knowledgeNode.getId());
        wrongQuestion.setSubject(response.getSubject());
        wrongQuestion.setStage(user.getStage());
        wrongQuestion.setQuestionType(response.getQuestionType());
        wrongQuestion.setDifficulty(response.getDifficulty());
        wrongQuestion.setCorrectAnswer(response.getCorrectAnswer());
        wrongQuestion.setErrorReason(response.getErrorReason());
        wrongQuestion.setAiAnalysis(response.getAiAnalysis());
        wrongQuestion.setAiSolution(response.getAiSolution());
        wrongQuestion.setAiStatus("SUCCESS");

    // 将错题信息插入数据库
        wrongQuestionMapper.insert(wrongQuestion);
        log.info("错题创建成功, userId={}, questionId={}, subject={}, knowledgeNodeId={}",
                userId, wrongQuestion.getId(), response.getSubject(), wrongQuestion.getKnowledgeNodeId());

    // 根据ID查询刚插入的错题信息
        WrongQuestion newWrongQuestion =  wrongQuestionMapper.selectById(wrongQuestion.getId());
    // 创建错题详情VO对象
        WrongQuestionCreateVO wrongQuestionCreateVO = new WrongQuestionCreateVO();
    // 将错题实体属性复制到VO对象中
        BeanUtils.copyProperties(newWrongQuestion, wrongQuestionCreateVO);
    // 返回新增错题VO对象
        return wrongQuestionCreateVO;
    }

    /**
     * 分页查询当前用户的错题列表。
     *
     * <p>分页参数兜底：pageNum 小于 1 时取 1，pageSize 小于 1 时取 10，且单页最多 50 条。
     * 学科、学段、知识点、掌握状态、题型按值精确过滤，关键字按题目内容模糊匹配；
     * 值为 null 或空字符串的过滤条件会被忽略。</p>
     *
     * <p>排序白名单：orderBy=updateTime 按更新时间倒序，orderBy=nextReviewTime 按下次复习时间正序，
     * 其余取值一律按创建时间倒序，避免前端传入任意字段排序。</p>
     *
     * @param wrongQuestionQueryDTO 分页参数与过滤条件
     * @return 错题列表分页结果
     */
    @Override
    public PageResult<WrongQuestionListVO> getWrongQuestionPage(WrongQuestionQueryDTO wrongQuestionQueryDTO) {
        Long userId = UserContext.getUserId();
        // 页码兜底，避免空值或负数传给分页插件
        if (wrongQuestionQueryDTO.getPageNum() == null || wrongQuestionQueryDTO.getPageNum() < 1){
            wrongQuestionQueryDTO.setPageNum(1);
        }
        long pageNum = wrongQuestionQueryDTO.getPageNum();
        // 每页条数兜底为 10
        if (wrongQuestionQueryDTO.getPageSize() == null || wrongQuestionQueryDTO.getPageSize() < 1){
            wrongQuestionQueryDTO.setPageSize(10);
        }
        // 单页最多 50 条，防止一次拉取过多数据拖慢响应
        long pageSize = Math.min(wrongQuestionQueryDTO.getPageSize(), 50);

        LambdaQueryWrapper<WrongQuestion> queryWrapper = new LambdaQueryWrapper<>();
        // 只查当前用户的错题；其余条件按「参数有值才拼接」的动态查询方式组装
        queryWrapper.eq(WrongQuestion::getUserId, userId)
                .eq(StringUtils.hasText(wrongQuestionQueryDTO.getSubject()), WrongQuestion::getSubject, wrongQuestionQueryDTO.getSubject())
                .eq(StringUtils.hasText(wrongQuestionQueryDTO.getStage()), WrongQuestion::getStage, wrongQuestionQueryDTO.getStage())
                .eq(wrongQuestionQueryDTO.getKnowledgeNodeId() != null, WrongQuestion::getKnowledgeNodeId, wrongQuestionQueryDTO.getKnowledgeNodeId())
                .eq(StringUtils.hasText(wrongQuestionQueryDTO.getMasteryStatus()), WrongQuestion::getMasteryStatus, wrongQuestionQueryDTO.getMasteryStatus())
                .eq(StringUtils.hasText(wrongQuestionQueryDTO.getQuestionType()), WrongQuestion::getQuestionType, wrongQuestionQueryDTO.getQuestionType())
                .eq(wrongQuestionQueryDTO.getDifficulty() != null, WrongQuestion::getDifficulty, wrongQuestionQueryDTO.getDifficulty())
                .ge(wrongQuestionQueryDTO.getStartTime() != null, WrongQuestion::getCreateTime, wrongQuestionQueryDTO.getStartTime())
                .le(wrongQuestionQueryDTO.getEndTime() != null, WrongQuestion::getCreateTime, wrongQuestionQueryDTO.getEndTime())
                .like(StringUtils.hasText(wrongQuestionQueryDTO.getKeyword()), WrongQuestion::getContent, wrongQuestionQueryDTO.getKeyword());

        // 章节 / 知识点筛选：同名节点可能同时存在系统与个人两条，按名称解析出全部知识点 id 再过滤
        List<Long> chapterIds = null;
        if (StringUtils.hasText(wrongQuestionQueryDTO.getChapter())) {
            chapterIds = knowledgeNodeMapper.selectList(new LambdaQueryWrapper<KnowledgeNode>()
                            .eq(KnowledgeNode::getLevel, 2)
                            .eq(StringUtils.hasText(wrongQuestionQueryDTO.getStage()), KnowledgeNode::getStage, wrongQuestionQueryDTO.getStage())
                            .eq(StringUtils.hasText(wrongQuestionQueryDTO.getSubject()), KnowledgeNode::getSubject, wrongQuestionQueryDTO.getSubject())
                            .eq(KnowledgeNode::getName, wrongQuestionQueryDTO.getChapter()))
                    .stream().map(KnowledgeNode::getId).toList();
            if (chapterIds.isEmpty()) {
                return PageResult.of(List.of(), 0L, pageNum, pageSize);
            }
        }
        if (chapterIds != null || StringUtils.hasText(wrongQuestionQueryDTO.getKnowledgePoint())) {
            List<Long> pointIds = knowledgeNodeMapper.selectList(new LambdaQueryWrapper<KnowledgeNode>()
                            .eq(KnowledgeNode::getLevel, 3)
                            .eq(StringUtils.hasText(wrongQuestionQueryDTO.getStage()), KnowledgeNode::getStage, wrongQuestionQueryDTO.getStage())
                            .eq(StringUtils.hasText(wrongQuestionQueryDTO.getSubject()), KnowledgeNode::getSubject, wrongQuestionQueryDTO.getSubject())
                            .eq(StringUtils.hasText(wrongQuestionQueryDTO.getKnowledgePoint()), KnowledgeNode::getName, wrongQuestionQueryDTO.getKnowledgePoint())
                            .in(chapterIds != null, KnowledgeNode::getParentId, chapterIds))
                    .stream().map(KnowledgeNode::getId).toList();
            if (pointIds.isEmpty()) {
                return PageResult.of(List.of(), 0L, pageNum, pageSize);
            }
            queryWrapper.in(WrongQuestion::getKnowledgeNodeId, pointIds);
        }

        // 排序字段走白名单：只允许 updateTime / nextReviewTime，其余按创建时间倒序兜底
        if ("updateTime".equals(wrongQuestionQueryDTO.getOrderBy())) {
            queryWrapper.orderByDesc(WrongQuestion::getUpdateTime);
        }else if ("nextReviewTime".equals(wrongQuestionQueryDTO.getOrderBy())) {
            queryWrapper.orderByAsc(WrongQuestion::getNextReviewTime);
        }else {
            queryWrapper.orderByDesc(WrongQuestion::getCreateTime);
        }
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

    /**
     * 查询错题详情。
     *
     * <p>按「id + 当前用户 id」查询，查不到即视为不存在；因此不会返回其他用户的错题。</p>
     *
     * @param id 错题 id
     * @return 错题详情
     * @throws BusinessException 错题不存在或不属于当前用户（404）
     */
    @Override
    public WrongQuestionDetailVO getWrongQuestionDetail(Long id) {
        Long userId = UserContext.getUserId();
        LambdaQueryWrapper<WrongQuestion> queryWrapper = new LambdaQueryWrapper<>();
        // 归属条件与 id 一起查询，实现数据隔离
        queryWrapper.eq(WrongQuestion::getUserId, userId)
                .eq(WrongQuestion::getId, id);
        WrongQuestion wrongQuestion = wrongQuestionMapper.selectOne(queryWrapper);
        if (wrongQuestion == null) {
            throw new BusinessException(404, "错题不存在");
        }
        WrongQuestionDetailVO wrongQuestionDetailVO = new WrongQuestionDetailVO();
        BeanUtils.copyProperties(wrongQuestion, wrongQuestionDetailVO);
        // knowledgeNodeId 为 0 表示 AI 分析时未匹配到知识点，此时不查库直接返回空名称
        if (wrongQuestion.getKnowledgeNodeId() != null && wrongQuestion.getKnowledgeNodeId() > 0) {
            KnowledgeNode knowledgeNode = knowledgeNodeMapper.selectById(wrongQuestion.getKnowledgeNodeId());
            if (knowledgeNode != null) {
                wrongQuestionDetailVO.setKnowledgeNodeName(knowledgeNode.getName());
            }
        }
        return wrongQuestionDetailVO;
    }

    /**
     * 修改错题的可编辑字段。
     *
     * <p>校验顺序：先确认错题归属当前用户（不存在返回 404），再校验内容字段（传了内容就不能是纯空白），
     * 最后要求至少传入一个可改字段，避免发起无意义的空更新。</p>
     *
     * <p>更新时以「id + 当前用户 id」为条件；MyBatis-Plus 默认忽略 null 字段，
     * 因此只会覆盖实际传入的字段。</p>
     *
     * @param id                     错题 id
     * @param wrongQuestionUpdateDTO 待修改的字段
     * @throws BusinessException 错题不存在（404）；内容为空白或所有字段都为空（400）
     */
    @Override
    public void updateWrongQuestion(Long id, WrongQuestionUpdateDTO wrongQuestionUpdateDTO) {
        Long userId = UserContext.getUserId();
        LambdaQueryWrapper<WrongQuestion> queryWrapper = new LambdaQueryWrapper<>();
        // 先用 count 校验归属，避免把别人的错题当成可修改对象
        queryWrapper.eq(WrongQuestion::getUserId, userId)
                .eq(WrongQuestion::getId, id);
        if (wrongQuestionMapper.selectCount(queryWrapper) == 0){
            throw new BusinessException(404, "错题不存在");
        }

        // 内容字段一旦传入就不允许是空白字符串，避免把题目改空
        if (wrongQuestionUpdateDTO.getContent() != null && !StringUtils.hasText(wrongQuestionUpdateDTO.getContent())) {
            throw new BusinessException(400, "题目内容不能为空");
        }
        //至少有一个字段为非空
        if ( wrongQuestionUpdateDTO.getQuestionType() == null
        && wrongQuestionUpdateDTO.getContent() == null
        && wrongQuestionUpdateDTO.getMyAnswer() == null
        && wrongQuestionUpdateDTO.getErrorReason() == null) {
            throw new BusinessException(400, "至少有一个字段为非空");
        }

        WrongQuestion wrongQuestion = new WrongQuestion();
        BeanUtils.copyProperties(wrongQuestionUpdateDTO, wrongQuestion);
        LambdaUpdateWrapper<WrongQuestion> updateWrapper = new LambdaUpdateWrapper<>();
        // 更新条件同样带 userId；MP 默认忽略 null 字段，未传的字段保持原值
        updateWrapper.eq(WrongQuestion::getUserId, userId)
                .eq(WrongQuestion::getId, id);
        wrongQuestionMapper.update(wrongQuestion, updateWrapper);
        log.info("错题修改成功, userId={}, questionId={}", userId, id);
    }

    /**
     * 删除错题（逻辑删除）。
     *
     * <p>先校验错题归属当前用户，再执行删除；由于实体字段上标注了 @TableLogic，
     * 实际是把 deleted 标记为已删除，记录仍保留在库中。</p>
     *
     * @param id 错题 id
     * @throws BusinessException 错题不存在或不属于当前用户（404）
     */
    @Override
    public void deleteWrongQuestion(Long id) {
        Long userId = UserContext.getUserId();
        LambdaQueryWrapper<WrongQuestion> deleteWrapper = new LambdaQueryWrapper<>();
        // 归属校验与删除共用同一条件，保证只会影响自己的错题
        deleteWrapper.eq(WrongQuestion::getUserId, userId)
                .eq(WrongQuestion::getId, id);
        if (wrongQuestionMapper.selectCount(deleteWrapper) == 0) {
            throw new BusinessException(404, "错题不存在");
        }
        // @TableLogic 生效，这里的 delete 实际是逻辑删除
        wrongQuestionMapper.delete(deleteWrapper);
        log.info("错题删除成功, userId={}, questionId={}", userId, id);
    }

    /**
     * 给错题打标签。
     * 先校验错题归属当前用户，再校验标签归属当前用户，最后判重后插入关联。
     */
    @Override
    public void addTag(Long questionId, Long tagId) {
        if (tagId == null) {
            throw new BusinessException(400, "标签 id 不能为空");
        }
        Long userId = UserContext.getUserId();
        // 先确认错题属于当前用户，避免给别人的错题打标签
        if (wrongQuestionMapper.selectCount(new LambdaQueryWrapper<WrongQuestion>()
                .eq(WrongQuestion::getUserId, userId)
                .eq(WrongQuestion::getId, questionId)) == 0) {
            throw new BusinessException(404, "错题不存在");
        }
        // 标签也必须是当前用户自己的，防止绑定他人标签
        if (tagMapper.selectCount(new LambdaQueryWrapper<Tag>()
                .eq(Tag::getUserId, userId)
                .eq(Tag::getId, tagId)) == 0) {
            throw new BusinessException(404, "标签不存在");
        }
        // 已绑定过则不重复插入，保证接口幂等
        if (questionTagMapper.selectCount(new LambdaQueryWrapper<QuestionTag>()
                .eq(QuestionTag::getQuestionId, questionId)
                .eq(QuestionTag::getTagId, tagId)) > 0) {
            return;
        }
        QuestionTag questionTag = new QuestionTag();
        questionTag.setQuestionId(questionId);
        questionTag.setTagId(tagId);
        questionTagMapper.insert(questionTag);
        log.info("错题打标签成功, userId={}, questionId={}, tagId={}", userId, questionId, tagId);
    }

    /**
     * 取消错题上的某个标签。
     */
    @Override
    public void removeTag(Long questionId, Long tagId) {
        Long userId = UserContext.getUserId();
        // 先校验错题归属，别人的错题不允许操作
        if (wrongQuestionMapper.selectCount(new LambdaQueryWrapper<WrongQuestion>()
                .eq(WrongQuestion::getUserId, userId)
                .eq(WrongQuestion::getId, questionId)) == 0) {
            throw new BusinessException(404, "错题不存在");
        }
        int deleted = questionTagMapper.delete(new LambdaQueryWrapper<QuestionTag>()
                .eq(QuestionTag::getQuestionId, questionId)
                .eq(QuestionTag::getTagId, tagId));
        // 没有删掉任何行说明本来就没有绑定，返回 404 让前端感知操作无效
        if (deleted == 0) {
            throw new BusinessException(404, "该错题未绑定此标签");
        }
        log.info("错题取消标签成功, userId={}, questionId={}, tagId={}", userId, questionId, tagId);
    }

    /**
     * 查询某道错题已打的标签列表。
     * 先查关联表拿到 tagId，再按当前用户过滤查询标签，避免越权拿到别人的标签。
     */
    @Override
    public List<TagVO> listTags(Long questionId) {
        Long userId = UserContext.getUserId();
        if (wrongQuestionMapper.selectCount(new LambdaQueryWrapper<WrongQuestion>()
                .eq(WrongQuestion::getUserId, userId)
                .eq(WrongQuestion::getId, questionId)) == 0) {
            throw new BusinessException(404, "错题不存在");
        }
        List<QuestionTag> questionTags = questionTagMapper.selectList(new LambdaQueryWrapper<QuestionTag>()
                .eq(QuestionTag::getQuestionId, questionId));
        // 没打过标签直接返回空列表，省去一次标签查询
        if (questionTags.isEmpty()) {
            return List.of();
        }
        List<Long> tagIds = questionTags.stream().map(QuestionTag::getTagId).toList();
        // 再按 userId 过滤标签，双重保证不会返回他人标签
        List<Tag> tags = tagMapper.selectList(new LambdaQueryWrapper<Tag>()
                .eq(Tag::getUserId, userId)
                .in(Tag::getId, tagIds));
        return tags.stream().map(tag -> {
            TagVO tagVO = new TagVO();
            BeanUtils.copyProperties(tag, tagVO);
            return tagVO;
        }).toList();
    }
}
