package com.zhuoxue.api.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zhuoxue.api.common.PageResult;
import com.zhuoxue.api.exception.BusinessException;
import com.zhuoxue.api.mapper.GeneratedQuestionMapper;
import com.zhuoxue.api.mapper.KnowledgeNodeMapper;
import com.zhuoxue.api.mapper.UserMapper;
import com.zhuoxue.api.mapper.WrongQuestionMapper;
import com.zhuoxue.api.model.ai.AiGenerateRequest;
import com.zhuoxue.api.model.dto.GeneratedQuestionQueryDTO;
import com.zhuoxue.api.model.dto.GeneratedQuestionSaveDTO;
import com.zhuoxue.api.model.dto.GeneratedQuestionUpdateDTO;
import com.zhuoxue.api.model.entity.GeneratedQuestion;
import com.zhuoxue.api.model.entity.KnowledgeNode;
import com.zhuoxue.api.model.entity.User;
import com.zhuoxue.api.model.entity.WrongQuestion;
import com.zhuoxue.api.model.vo.GeneratedQuestionVO;
import com.zhuoxue.api.security.UserContext;
import com.zhuoxue.api.service.AiService;
import com.zhuoxue.api.service.GeneratedQuestionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class GeneratedQuestionServiceImpl implements GeneratedQuestionService {

    private final WrongQuestionMapper wrongQuestionMapper;

    private final KnowledgeNodeMapper knowledgeNodeMapper;

    private final GeneratedQuestionMapper generatedQuestionMapper;

    private final UserMapper userMapper;

    private final AiService aiService;

    @Override
    public GeneratedQuestionVO generateQuestionByWrong(String id) {
        Long userId = UserContext.getUserId();
        WrongQuestion wrongQuestion = wrongQuestionMapper.selectById(id);
        if (wrongQuestion == null || !userId.equals(wrongQuestion.getUserId())) {
            throw new BusinessException(400, "错题不存在");
        }
        User user = requireUserWithStage(userId, "请先选择学段后再生成题目");
        KnowledgeNode knowledgeNode = knowledgeNodeMapper.selectById(wrongQuestion.getKnowledgeNodeId());
        if (knowledgeNode == null) {
            throw new BusinessException(400, "知识点不存在");
        }
        AiGenerateRequest request = new AiGenerateRequest();
        request.setUserId(userId);
        request.setStage(user.getStage());
        request.setSubject(wrongQuestion.getSubject());
        request.setChapter(resolveChapterName(knowledgeNode));
        request.setKnowledgePoint(knowledgeNode.getName());
        request.setQuestionType(wrongQuestion.getQuestionType());
        request.setDifficulty(wrongQuestion.getDifficulty() == null ? 3 : wrongQuestion.getDifficulty());
        request.setContent(wrongQuestion.getContent());
        GeneratedQuestionVO generatedQuestionVO;
        try {
            generatedQuestionVO = aiService.generate(request);
        } catch (Exception e) {
            log.error("生成题目失败, userId={}, wrongQuestionId={}", userId, id, e);
            throw new BusinessException(500, "生成题目失败");
        }

        if (generatedQuestionVO == null) {
            log.error("AI 生成题目返回为空, userId={}, wrongQuestionId={}", userId, id);
            throw new BusinessException(500, "生成题目失败");
        }

        generatedQuestionVO.setKnowledgeNodeName(knowledgeNode.getName());
        return generatedQuestionVO;
    }

    @Override
    public GeneratedQuestionVO saveGeneratedQuestion(GeneratedQuestionSaveDTO saveDTO) {
        Long userId = UserContext.getUserId();
        if (!StringUtils.hasText(saveDTO.getContent())) {
            throw new BusinessException(400, "题目内容不能为空");
        }
        if (saveDTO.getSourceQuestionId() == null && saveDTO.getKnowledgeNodeId() == null) {
            throw new BusinessException(400, "来源错题ID和知识点ID不能同时为空");
        }
        User user = requireUserWithStage(userId, "请先选择学段后再保存题目");
        Long sourceQuestionId = null;
        Long knowledgeNodeId;
        String subject;
        String stage;
        if (saveDTO.getSourceQuestionId() != null) {
            WrongQuestion wrongQuestion = wrongQuestionMapper.selectById(saveDTO.getSourceQuestionId());
            if (wrongQuestion == null || !userId.equals(wrongQuestion.getUserId())) {
                throw new BusinessException(400, "错题不存在");
            }
            sourceQuestionId = wrongQuestion.getId();
            knowledgeNodeId = wrongQuestion.getKnowledgeNodeId();
            subject = wrongQuestion.getSubject();
            stage = wrongQuestion.getStage();
        } else {
            knowledgeNodeId = saveDTO.getKnowledgeNodeId();
            subject = null;
            stage = null;
        }
        if (knowledgeNodeId == null) {
            throw new BusinessException(400, "知识点不存在");
        }
        KnowledgeNode knowledgeNode = knowledgeNodeMapper.selectById(knowledgeNodeId);
        if (knowledgeNode == null) {
            throw new BusinessException(400, "知识点不存在");
        }
        if (subject == null) {
            subject = knowledgeNode.getSubject();
        }
        if (stage == null) {
            stage = knowledgeNode.getStage() == null ? user.getStage() : knowledgeNode.getStage();
        }
        GeneratedQuestion generatedQuestion = new GeneratedQuestion();
        generatedQuestion.setUserId(userId);
        generatedQuestion.setSourceQuestionId(sourceQuestionId);
        generatedQuestion.setKnowledgeNodeId(knowledgeNodeId);
        generatedQuestion.setSubject(subject);
        generatedQuestion.setStage(stage);
        generatedQuestion.setQuestionType(saveDTO.getQuestionType());
        generatedQuestion.setDifficulty(saveDTO.getDifficulty() == null ? 3 : saveDTO.getDifficulty());
        generatedQuestion.setContent(saveDTO.getContent());
        generatedQuestion.setAnswer(saveDTO.getAnswer());
        generatedQuestion.setAnalysis(saveDTO.getAnalysis());
        generatedQuestion.setVerified(saveDTO.getVerified() == null ? 0 : saveDTO.getVerified());
        generatedQuestion.setVerifyNote(saveDTO.getVerifyNote());
        generatedQuestion.setCreateTime(LocalDateTime.now());
        generatedQuestionMapper.insert(generatedQuestion);
        log.info("生成题目保存成功, userId={}, sourceQuestionId={}, knowledgeNodeId={}, generatedQuestionId={}",
                userId, sourceQuestionId, knowledgeNodeId, generatedQuestion.getId());
        return toVO(generatedQuestion, knowledgeNode.getName());
    }

    @Override
    public GeneratedQuestionVO generateQuestionByKnowledge(String id, String questionType, Integer difficulty) {
        Long userId = UserContext.getUserId();
        KnowledgeNode knowledgeNode = knowledgeNodeMapper.selectById(id);
        if (knowledgeNode == null) {
            throw new BusinessException(400, "知识点不存在");
        }
        User user = requireUserWithStage(userId, "请先选择学段后再生成题目");
        AiGenerateRequest request = new AiGenerateRequest();
        request.setUserId(userId);
        request.setStage(user.getStage());
        request.setSubject(knowledgeNode.getSubject() == null ? "" : knowledgeNode.getSubject());
        request.setChapter(resolveChapterName(knowledgeNode));
        request.setKnowledgePoint(knowledgeNode.getName());
        request.setQuestionType(StringUtils.hasText(questionType) ? questionType : "解答题");
        request.setDifficulty(difficulty == null ? 3 : Math.max(1, Math.min(5, difficulty)));
        GeneratedQuestionVO generatedQuestionVO;
        try {
            generatedQuestionVO = aiService.generate(request);
        } catch (Exception e) {
            log.error("生成题目失败, userId={}, knowledgeNodeId={}", userId, id, e);
            throw new BusinessException(500, "生成题目失败");
        }

        if (generatedQuestionVO == null) {
            log.error("AI 生成题目返回为空, userId={}, knowledgeNodeId={}", userId, id);
            throw new BusinessException(500, "生成题目失败");
        }
        log.info("AI 生成题目成功（未入库）, userId={}, knowledgeNodeId={}", userId, knowledgeNode.getId());
        generatedQuestionVO.setKnowledgeNodeId(knowledgeNode.getId());
        generatedQuestionVO.setSubject(knowledgeNode.getSubject());
        generatedQuestionVO.setStage(user.getStage());
        generatedQuestionVO.setKnowledgeNodeName(knowledgeNode.getName());
        return generatedQuestionVO;
    }

    @Override
    public PageResult<GeneratedQuestionVO> pageGeneratedQuestions(GeneratedQuestionQueryDTO query) {
        Long userId = UserContext.getUserId();
        int pageNum = query.getPageNum() == null || query.getPageNum() < 1 ? 1 : query.getPageNum();
        int pageSize = query.getPageSize() == null || query.getPageSize() < 1 ? 10 : Math.min(query.getPageSize(), 50);
        LambdaQueryWrapper<GeneratedQuestion> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(GeneratedQuestion::getUserId, userId)
                .eq(StringUtils.hasText(query.getSubject()), GeneratedQuestion::getSubject, query.getSubject())
                .eq(StringUtils.hasText(query.getQuestionType()), GeneratedQuestion::getQuestionType, query.getQuestionType())
                .eq(query.getKnowledgeNodeId() != null, GeneratedQuestion::getKnowledgeNodeId, query.getKnowledgeNodeId())
                .like(StringUtils.hasText(query.getKeyword()), GeneratedQuestion::getContent, query.getKeyword())
                .orderByDesc(GeneratedQuestion::getCreateTime);
        Page<GeneratedQuestion> page = generatedQuestionMapper.selectPage(new Page<>(pageNum, pageSize), queryWrapper);
        List<Long> nodeIds = page.getRecords().stream()
                .map(GeneratedQuestion::getKnowledgeNodeId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, String> nodeNames = loadKnowledgeNodeNames(nodeIds);
        List<GeneratedQuestionVO> records = page.getRecords().stream()
                .map(item -> toVO(item, nodeNames.get(item.getKnowledgeNodeId())))
                .toList();
        return PageResult.of(records, page.getTotal(), pageNum, pageSize);
    }

    @Override
    public GeneratedQuestionVO getGeneratedQuestion(Long id) {
        GeneratedQuestion question = requireOwnQuestion(id);
        String nodeName = null;
        if (question.getKnowledgeNodeId() != null) {
            KnowledgeNode knowledgeNode = knowledgeNodeMapper.selectById(question.getKnowledgeNodeId());
            if (knowledgeNode != null) {
                nodeName = knowledgeNode.getName();
            }
        }
        return toVO(question, nodeName);
    }

    @Override
    public void updateGeneratedQuestion(Long id, GeneratedQuestionUpdateDTO updateDTO) {
        requireOwnQuestion(id);
        if (updateDTO.getContent() != null && !StringUtils.hasText(updateDTO.getContent())) {
            throw new BusinessException(400, "题目内容不能为空");
        }
        if (updateDTO.getQuestionType() == null
                && updateDTO.getDifficulty() == null
                && updateDTO.getContent() == null
                && updateDTO.getAnswer() == null
                && updateDTO.getAnalysis() == null) {
            throw new BusinessException(400, "至少有一个字段需要修改");
        }
        GeneratedQuestion question = new GeneratedQuestion();
        BeanUtils.copyProperties(updateDTO, question);
        LambdaUpdateWrapper<GeneratedQuestion> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(GeneratedQuestion::getUserId, UserContext.getUserId())
                .eq(GeneratedQuestion::getId, id);
        generatedQuestionMapper.update(question, updateWrapper);
        log.info("生成题目修改成功, userId={}, generatedQuestionId={}", UserContext.getUserId(), id);
    }

    @Override
    public void deleteGeneratedQuestion(Long id) {
        requireOwnQuestion(id);
        LambdaQueryWrapper<GeneratedQuestion> deleteWrapper = new LambdaQueryWrapper<>();
        deleteWrapper.eq(GeneratedQuestion::getUserId, UserContext.getUserId())
                .eq(GeneratedQuestion::getId, id);
        generatedQuestionMapper.delete(deleteWrapper);
        log.info("生成题目删除成功, userId={}, generatedQuestionId={}", UserContext.getUserId(), id);
    }

    /**
     * 查询属于当前用户的生成题目，不存在或不属于本人时抛 404。
     */
    private GeneratedQuestion requireOwnQuestion(Long id) {
        LambdaQueryWrapper<GeneratedQuestion> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(GeneratedQuestion::getUserId, UserContext.getUserId())
                .eq(GeneratedQuestion::getId, id);
        GeneratedQuestion question = generatedQuestionMapper.selectOne(queryWrapper);
        if (question == null) {
            throw new BusinessException(404, "生成题目不存在");
        }
        return question;
    }

    /**
     * 批量查询知识点名称，key 为知识点 id。
     */
    private Map<Long, String> loadKnowledgeNodeNames(List<Long> nodeIds) {
        if (nodeIds == null || nodeIds.isEmpty()) {
            return Map.of();
        }
        return knowledgeNodeMapper.selectBatchIds(nodeIds).stream()
                .collect(Collectors.toMap(KnowledgeNode::getId, KnowledgeNode::getName, (a, b) -> a));
    }

    /**
     * 取知识点所属章节名称：知识点节点的父节点即章节，父节点缺失时返回空串。
     */
    private String resolveChapterName(KnowledgeNode knowledgeNode) {
        if (knowledgeNode.getParentId() == null) {
            return "";
        }
        KnowledgeNode chapter = knowledgeNodeMapper.selectById(knowledgeNode.getParentId());
        return chapter == null ? "" : chapter.getName();
    }

    private GeneratedQuestionVO toVO(GeneratedQuestion question, String knowledgeNodeName) {
        GeneratedQuestionVO vo = new GeneratedQuestionVO();
        BeanUtils.copyProperties(question, vo);
        vo.setKnowledgeNodeName(knowledgeNodeName);
        return vo;
    }

    /**
     * 校验当前用户存在且已选择学段，未选择时抛出业务异常引导用户先去设置。
     *
     * @param userId      当前登录用户 id
     * @param emptyStageMsg 学段为空时的提示文案
     * @return 已选择学段的用户
     */
    private User requireUserWithStage(Long userId, String emptyStageMsg) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (user.getStage() == null || user.getStage().isBlank()) {
            throw new BusinessException(400, emptyStageMsg);
        }
        return user;
    }
}
