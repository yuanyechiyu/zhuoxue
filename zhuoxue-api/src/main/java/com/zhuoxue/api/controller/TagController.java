package com.zhuoxue.api.controller;

import com.zhuoxue.api.common.R;
import com.zhuoxue.api.exception.BusinessException;
import com.zhuoxue.api.model.dto.TagDTO;
import com.zhuoxue.api.model.vo.TagVO;
import com.zhuoxue.api.service.TagService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 标签管理控制器：提供错题标签的增删改查接口。
 *
 * <p>路由前缀为 /api/tag，所有接口均需登录（请求头携带 Authorization: Bearer &lt;token&gt;），
 * 且只能操作当前登录用户自己的标签。</p>
 */
@Tag(name = "标签管理", description = "错题标签的增删改查")
@SecurityRequirement(name = "Authorization")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/tag")
public class TagController {

    private final TagService tagService;

    /**
     * 创建标签。
     *
     * <p>标签归属当前登录用户，名称必填；同一用户下的标签名称不允许重复。</p>
     *
     * @param tagCreateDTO 标签创建参数（name 必填，color 可选）
     * @return 新建的标签信息
     * @throws BusinessException 名称为空（400）或名称已存在（400）时抛出
     */
    @Operation(summary = "创建标签", description = "同一用户下标签名称不可重复")
    @PostMapping
    public R<TagVO> createTag(@RequestBody TagDTO tagCreateDTO) {
        return R.ok(tagService.createTag(tagCreateDTO));
    }

    /**
     * 修改标签。
     *
     * <p>仅允许修改本人标签，可更新名称与颜色，名称不允许为空。</p>
     *
     * @param id     标签 id
     * @param tagDTO 新的标签名称与颜色
     * @return 修改后的标签信息
     * @throws BusinessException 标签不存在或不属于当前用户（400）、名称为空（400）时抛出
     */
    @Operation(summary = "修改标签", description = "仅能修改本人标签")
    @PutMapping("/{id}")
    public R<TagVO> updateTag(@Parameter(description = "标签 id", required = true) @PathVariable("id") Long id,
                              @RequestBody TagDTO tagDTO) {
        return R.ok(tagService.updateTag(id, tagDTO));
    }

    /**
     * 查询标签详情。
     *
     * @param id 标签 id
     * @return 标签信息
     * @throws BusinessException 标签不存在或不属于当前用户（400）时抛出
     */
    @Operation(summary = "查询标签详情")
    @GetMapping("/{id}")
    public R<TagVO> getTag(@Parameter(description = "标签 id", required = true) @PathVariable("id") Long id) {
        return R.ok(tagService.getTag(id));
    }

    /**
     * 查询当前登录用户的全部标签。
     *
     * @return 标签列表，没有标签时返回空列表
     */
    @Operation(summary = "查询标签列表", description = "返回当前用户的全部标签")
    @GetMapping("/list")
    public R<List<TagVO>> listTag() {
        return R.ok(tagService.listTag());
    }

    /**
     * 删除标签。
     *
     * <p>删除标签的同时会解除该标签与错题的关联关系，仅能删除本人标签。</p>
     *
     * @param id 标签 id
     * @throws BusinessException 标签不存在或不属于当前用户（400）时抛出
     */
    @Operation(summary = "删除标签", description = "仅能删除本人标签")
    @DeleteMapping("/{id}")
    public R<Void> deleteTag(@Parameter(description = "标签 id", required = true) @PathVariable("id") Long id) {
        tagService.deleteTag(id);
        return R.ok();
    }

}
