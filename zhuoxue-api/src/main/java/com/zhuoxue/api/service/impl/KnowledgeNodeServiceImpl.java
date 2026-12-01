package com.zhuoxue.api.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.zhuoxue.api.common.UserStages;
import com.zhuoxue.api.exception.BusinessException;
import com.zhuoxue.api.mapper.KnowledgeNodeMapper;
import com.zhuoxue.api.mapper.WrongQuestionMapper;
import com.zhuoxue.api.model.dto.KnowledgeNodeCreateDTO;
import com.zhuoxue.api.model.dto.KnowledgeNodeUpdateDTO;
import com.zhuoxue.api.model.entity.KnowledgeNode;
import com.zhuoxue.api.model.entity.WrongQuestion;
import com.zhuoxue.api.model.vo.KnowledgeNodeCreateVO;
import com.zhuoxue.api.model.vo.KnowledgeNodeVO;
import com.zhuoxue.api.security.UserContext;
import com.zhuoxue.api.service.KnowledgeNodeService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class KnowledgeNodeServiceImpl implements KnowledgeNodeService {

    private static final long SYSTEM_USER_ID = 0L;

    private final KnowledgeNodeMapper knowledgeNodeMapper;

    private final WrongQuestionMapper wrongQuestionMapper;

    @Override
    public KnowledgeNodeCreateVO createKnowledgeNode(KnowledgeNodeCreateDTO dto) {
        Long userId = UserContext.getUserId();
        String name = dto.getName() == null ? "" : dto.getName().trim();
        if (!StringUtils.hasText(name)) {
            throw new BusinessException(400, "节点名称不能为空");
        }
        Integer level = dto.getLevel();
        if (level == null || level < 1 || level > 3) {
            throw new BusinessException(400, "无效的节点级别");
        }
        String stage = dto.getStage();
        String subject = dto.getSubject() == null ? null : dto.getSubject().trim();
        Long parentId = 0L;
        if (level == 1) {
            if (!UserStages.isValid(stage)) {
                throw new BusinessException(400, "无效的学段");
            }
            if (!StringUtils.hasText(subject)) {
                subject = name;
            }
        } else {
            if (dto.getParentId() == null || dto.getParentId() <= 0) {
                throw new BusinessException(400, "请选择父节点");
            }
            KnowledgeNode parent = knowledgeNodeMapper.selectById(dto.getParentId());
            if (!isVisible(parent, userId)) {
                throw new BusinessException(400, "父节点不存在");
            }
            if (parent.getLevel() == null || parent.getLevel() != level - 1) {
                throw new BusinessException(400, "父节点层级不正确");
            }
            parentId = parent.getId();
            stage = parent.getStage();
            subject = parent.getSubject();
        }
        Long sameNameCount = knowledgeNodeMapper.selectCount(new LambdaQueryWrapper<KnowledgeNode>()
                .eq(KnowledgeNode::getUserId, userId)
                .eq(KnowledgeNode::getStage, stage)
                .eq(KnowledgeNode::getParentId, parentId)
                .eq(KnowledgeNode::getName, name));
        if (sameNameCount != null && sameNameCount > 0) {
            throw new BusinessException(400, "同级下已存在同名节点");
        }
        KnowledgeNode knowledgeNode = new KnowledgeNode();
        knowledgeNode.setUserId(userId);
        knowledgeNode.setParentId(parentId);
        knowledgeNode.setStage(stage);
        knowledgeNode.setSubject(subject);
        knowledgeNode.setName(name);
        knowledgeNode.setLevel(level);
        knowledgeNodeMapper.insert(knowledgeNode);
        KnowledgeNodeCreateVO vo = new KnowledgeNodeCreateVO();
        BeanUtils.copyProperties(knowledgeNode, vo);
        return vo;
    }

    @Override
    public List<KnowledgeNodeVO> listSubjects(String stage) {
        return listByLevel(stage, null, 1);
    }

    @Override
    public List<KnowledgeNodeVO> listChapters(String stage, String subject) {
        if (!StringUtils.hasText(subject)) {
            throw new BusinessException(400, "请选择学科");
        }
        return listByLevel(stage, subject, 2);
    }

    @Override
    public List<KnowledgeNodeVO> listKnowledgePoints(String stage, String subject, String chapter) {
        if (!UserStages.isValid(stage) || !StringUtils.hasText(subject) || !StringUtils.hasText(chapter)) {
            throw new BusinessException(400, "请选择学科和章节");
        }
        Long userId = UserContext.getUserId();
        List<Long> chapterIds = knowledgeNodeMapper.selectList(visibleQuery(userId)
                        .eq(KnowledgeNode::getLevel, 2).eq(KnowledgeNode::getStage, stage)
                        .eq(KnowledgeNode::getSubject, subject).eq(KnowledgeNode::getName, chapter))
                .stream().map(KnowledgeNode::getId).toList();
        if (chapterIds.isEmpty()) {
            return new ArrayList<>();
        }
        Map<String, KnowledgeNode> distinct = new LinkedHashMap<>();
        for (KnowledgeNode node : knowledgeNodeMapper.selectList(visibleQuery(userId)
                .eq(KnowledgeNode::getLevel, 3).in(KnowledgeNode::getParentId, chapterIds)
                .orderByAsc(KnowledgeNode::getUserId).orderByAsc(KnowledgeNode::getId))) {
            distinct.putIfAbsent(node.getName(), node);
        }
        return distinct.values().stream().map(this::toVO).toList();
    }

    @Override
    public void updateKnowledgeNode(Long id, KnowledgeNodeUpdateDTO dto) {
        Long userId = UserContext.getUserId();
        KnowledgeNode node = requireOwnNode(id, userId, "修改");
        String name = dto.getName() == null ? "" : dto.getName().trim();
        if (!StringUtils.hasText(name)) {
            throw new BusinessException(400, "节点名称不能为空");
        }
        Long sameNameCount = knowledgeNodeMapper.selectCount(new LambdaQueryWrapper<KnowledgeNode>()
                .eq(KnowledgeNode::getUserId, userId).eq(KnowledgeNode::getStage, node.getStage())
                .eq(KnowledgeNode::getParentId, node.getParentId())
                .eq(KnowledgeNode::getName, name).ne(KnowledgeNode::getId, id));
        if (sameNameCount != null && sameNameCount > 0) {
            throw new BusinessException(400, "同级下已存在同名节点");
        }
        if (node.getLevel() != null && node.getLevel() == 1 && !name.equals(node.getName())) {
            knowledgeNodeMapper.update(null, new LambdaUpdateWrapper<KnowledgeNode>()
                    .eq(KnowledgeNode::getUserId, userId).eq(KnowledgeNode::getStage, node.getStage())
                    .eq(KnowledgeNode::getSubject, node.getSubject()).set(KnowledgeNode::getSubject, name));
            node.setSubject(name);
        }
        node.setName(name);
        knowledgeNodeMapper.updateById(node);
    }

    @Override
    public void deleteKnowledgeNode(Long id) {
        Long userId = UserContext.getUserId();
        requireOwnNode(id, userId, "删除");
        Long childCount = knowledgeNodeMapper.selectCount(new LambdaQueryWrapper<KnowledgeNode>()
                .eq(KnowledgeNode::getParentId, id).eq(KnowledgeNode::getUserId, userId));
        if (childCount != null && childCount > 0) {
            throw new BusinessException(400, "请先删除该节点下的子节点");
        }
        Long wrongCount = wrongQuestionMapper.selectCount(new LambdaQueryWrapper<WrongQuestion>()
                .eq(WrongQuestion::getKnowledgeNodeId, id));
        if (wrongCount != null && wrongCount > 0) {
            throw new BusinessException(400, "该知识点下还有错题，无法删除");
        }
        knowledgeNodeMapper.deleteById(id);
    }

    private List<KnowledgeNodeVO> listByLevel(String stage, String subject, int level) {
        if (!UserStages.isValid(stage)) {
            throw new BusinessException(400, "无效的学段");
        }
        LambdaQueryWrapper<KnowledgeNode> query = visibleQuery(UserContext.getUserId())
                .eq(KnowledgeNode::getLevel, level).eq(KnowledgeNode::getStage, stage)
                .orderByAsc(KnowledgeNode::getUserId).orderByAsc(KnowledgeNode::getId);
        if (StringUtils.hasText(subject)) {
            query.eq(KnowledgeNode::getSubject, subject);
        }
        Map<String, KnowledgeNode> distinct = new LinkedHashMap<>();
        for (KnowledgeNode node : knowledgeNodeMapper.selectList(query)) {
            distinct.putIfAbsent(node.getName(), node);
        }
        return distinct.values().stream().map(this::toVO).toList();
    }

    private KnowledgeNode requireOwnNode(Long id, Long userId, String action) {
        KnowledgeNode node = knowledgeNodeMapper.selectById(id);
        if (node == null) {
            throw new BusinessException(400, "知识点不存在");
        }
        if (node.getUserId() != null && node.getUserId() == SYSTEM_USER_ID) {
            throw new BusinessException(400, "系统初始知识点不可" + action);
        }
        if (!userId.equals(node.getUserId())) {
            throw new BusinessException(400, "无权" + action + "该知识点");
        }
        return node;
    }

    private LambdaQueryWrapper<KnowledgeNode> visibleQuery(Long userId) {
        return new LambdaQueryWrapper<KnowledgeNode>().in(KnowledgeNode::getUserId, SYSTEM_USER_ID, userId);
    }

    private boolean isVisible(KnowledgeNode node, Long userId) {
        return node != null && node.getUserId() != null
                && (node.getUserId() == SYSTEM_USER_ID || node.getUserId().equals(userId));
    }

    private KnowledgeNodeVO toVO(KnowledgeNode node) {
        KnowledgeNodeVO vo = new KnowledgeNodeVO();
        BeanUtils.copyProperties(node, vo);
        return vo;
    }
}
