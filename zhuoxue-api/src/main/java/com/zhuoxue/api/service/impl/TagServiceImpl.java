package com.zhuoxue.api.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zhuoxue.api.exception.BusinessException;
import com.zhuoxue.api.mapper.QuestionTagMapper;
import com.zhuoxue.api.mapper.TagMapper;
import com.zhuoxue.api.model.dto.TagDTO;
import com.zhuoxue.api.model.entity.QuestionTag;
import com.zhuoxue.api.model.entity.Tag;
import com.zhuoxue.api.model.vo.TagVO;
import com.zhuoxue.api.security.UserContext;
import com.zhuoxue.api.service.TagService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 标签服务的具体实现。
 *
 * <p>提供标签的新增、修改、删除与查询。标签按用户隔离：创建时写入当前登录用户 id，
 * 之后的查询、修改、删除都要求标签归属当前用户，防止操作他人数据。</p>
 *
 * <p>关键依赖：{@link TagMapper} 管理标签本身；{@link QuestionTagMapper} 维护
 * 「错题-标签」关联表，删除标签时会一并清理关联记录，避免残留指向已删除标签的孤儿数据。</p>
 *
 * <p>本类未声明事务注解，删除标签与清理关联是两次独立执行；归属校验统一返回「标签不存在」，
 * 避免暴露标签是否属于他人。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TagServiceImpl implements TagService {

    private final TagMapper tagMapper;

    private final QuestionTagMapper questionTagMapper;

    /**
     * 新建标签。
     *
     * <p>先按「标签名 + 当前用户」校验是否有同名标签，重复则拒绝；再校验名称非空；
     * 最后写入数据库并返回新建结果。颜色字段原样保存，不做格式校验。</p>
     *
     * @param tagDTO 标签名称与颜色
     * @return 新建成功的标签信息
     * @throws BusinessException 同一用户下名称重复（400）或名称为空（400）
     */
    @Override
    public TagVO createTag(TagDTO tagDTO) {
        Long userId = UserContext.getUserId();
        // 同一用户下标签名要求唯一，此校验在非空校验之前执行（保持原有校验顺序）
        if (tagMapper.selectOne(new LambdaQueryWrapper<Tag>().eq(Tag::getName, tagDTO.getName()).eq(Tag::getUserId, userId)) != null) {
            throw new BusinessException(400, "标签名称已存在");
        }
        Tag tag = new Tag();
        tag.setUserId(userId);
        if (!StringUtils.hasText(tagDTO.getName())) {
            throw new BusinessException(400, "标签名称不能为空");
        }
        tag.setName(tagDTO.getName());
        tag.setColor(tagDTO.getColor());
        tagMapper.insert(tag);
        log.info("标签创建成功, userId={}, tagId={}, name={}", userId, tag.getId(), tag.getName());
        TagVO tagVO = new TagVO();
        BeanUtils.copyProperties(tag, tagVO);
        return tagVO;
    }

    /**
     * 修改标签的名称与颜色。
     *
     * <p>先按 id 查询并校验归属当前用户（不存在或不属于当前用户统一报「标签不存在」），
     * 再校验名称非空，最后更新名称与颜色。注意：本方法不校验改名后是否与已有标签重名。</p>
     *
     * @param id     标签 id
     * @param tagDTO 新的名称与颜色
     * @return 修改后的标签信息
     * @throws BusinessException 标签不存在/不属于当前用户、名称为空（400）
     */
    @Override
    public TagVO updateTag(Long id,TagDTO tagDTO) {
        Tag tag = tagMapper.selectById(id);
        // id 与归属人双重校验，防止越权修改别人的标签；归属不符同样按「不存在」处理
        if (tag == null || !tag.getUserId().equals(UserContext.getUserId())) {
            throw new BusinessException(400, "标签不存在");
        }
        if (!StringUtils.hasText(tagDTO.getName())) {
            throw new BusinessException(400, "标签名称不能为空");
        }
        tag.setName(tagDTO.getName());
        tag.setColor(tagDTO.getColor());
        // 按 id 更新；MyBatis-Plus 默认忽略 null 字段，因此 color 为 null 时保留原值
        tagMapper.updateById(tag);
        log.info("标签更新成功, userId={}, tagId={}, name={}", tag.getUserId(), tag.getId(), tag.getName());
        TagVO tagVO = new TagVO();
        BeanUtils.copyProperties(tag, tagVO);
        return tagVO;
    }

    /**
     * 删除标签，并清理该标签与错题的所有绑定关系。
     *
     * <p>删除前校验标签归属当前用户；随后删除标签本身，再删除 question_tag 中
     * 所有引用该标签的关联行，保证不会残留孤儿关联。</p>
     *
     * @param id 标签 id
     * @throws BusinessException 标签不存在或不属于当前用户（400）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteTag(Long id) {
        Tag tag = tagMapper.selectOne(new LambdaQueryWrapper<Tag>().eq(Tag::getId, id));
        // 归属校验失败统一提示「标签不存在」，不透露该 id 是否真实存在
        if (tag == null || !tag.getUserId().equals(UserContext.getUserId())) {
            throw new BusinessException(400, "标签不存在");
        }
        tagMapper.deleteById(id);
        // 再清理关联表，避免错题继续引用一个已被删除的标签
        int removedRelations = questionTagMapper.delete(new LambdaQueryWrapper<QuestionTag>().eq(QuestionTag::getTagId, id));
        log.info("标签删除成功, userId={}, tagId={}, removedRelations={}", tag.getUserId(), id, removedRelations);
    }

    /**
     * 查询单个标签详情。
     *
     * @param id 标签 id
     * @return 标签信息
     * @throws BusinessException 标签不存在或不属于当前用户（400）
     */
    @Override
    public TagVO getTag(Long id) {
        Tag tag = tagMapper.selectOne(new LambdaQueryWrapper<Tag>().eq(Tag::getId, id));
        if (tag == null || !tag.getUserId().equals(UserContext.getUserId())) {
            throw new BusinessException(400, "标签不存在");
        }
        TagVO tagVO = new TagVO();
        BeanUtils.copyProperties(tag, tagVO);
        return tagVO;
    }

    /**
     * 查询当前登录用户的全部标签。
     *
     * @return 当前用户的标签列表，没有标签时返回空列表
     */
    @Override
    public List<TagVO> listTag() {
        Long userId = UserContext.getUserId();
        LambdaQueryWrapper<Tag> queryWrapper = new LambdaQueryWrapper<>();
        // 只返回自己的标签，按用户 id 过滤，避免看到他人数据
        queryWrapper.eq(Tag::getUserId, userId);
        List<Tag> tagList = tagMapper.selectList(queryWrapper);
        return tagList.stream().map(tag -> {
            TagVO tagVO = new TagVO();
            BeanUtils.copyProperties(tag, tagVO);
            return tagVO;
        }).toList();
    }
}
