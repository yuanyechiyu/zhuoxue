package com.zhuoxue.api.service;

import com.zhuoxue.api.model.dto.TagDTO;
import com.zhuoxue.api.model.vo.TagVO;

import java.util.List;

/**
 * 标签服务接口：负责当前登录用户错题标签的增删改查。
 *
 * <p>标签按用户隔离，所有操作只作用于当前用户自己的标签，
 * 同一用户下标签名称不允许重复。</p>
 */
public interface TagService {

    /**
     * 创建标签，归属当前登录用户。
     *
     * @param tagDTO 标签信息（名称必填，颜色可选）
     * @return 新建的标签信息
     * @throws BusinessException 标签名称为空（400）或同一用户下名称已存在（400）时抛出
     */
    TagVO createTag(TagDTO tagDTO);

    /**
     * 修改标签的名称与颜色，仅能修改本人标签。
     *
     * @param id     标签 id
     * @param tagDTO 新的标签信息
     * @return 修改后的标签信息
     * @throws BusinessException 标签不存在或不属于当前用户（400）、名称为空（400）时抛出
     */
    TagVO updateTag(Long id, TagDTO tagDTO);

    /**
     * 删除标签，并同步解除该标签与错题的关联关系。
     *
     * @param id 标签 id
     * @throws BusinessException 标签不存在或不属于当前用户（400）时抛出
     */
    void deleteTag(Long id);

    /**
     * 查询标签详情，仅能查询本人标签。
     *
     * @param id 标签 id
     * @return 标签信息
     * @throws BusinessException 标签不存在或不属于当前用户（400）时抛出
     */
    TagVO getTag(Long id);

    /**
     * 查询当前登录用户的全部标签。
     *
     * @return 标签列表，没有标签时返回空列表
     */
    List<TagVO> listTag();
}
