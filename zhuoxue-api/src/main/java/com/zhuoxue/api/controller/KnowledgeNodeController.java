package com.zhuoxue.api.controller;

import com.zhuoxue.api.common.R;
import com.zhuoxue.api.model.dto.KnowledgeNodeCreateDTO;
import com.zhuoxue.api.model.dto.KnowledgeNodeUpdateDTO;
import com.zhuoxue.api.model.vo.KnowledgeNodeCreateVO;
import com.zhuoxue.api.model.vo.KnowledgeNodeVO;
import com.zhuoxue.api.service.KnowledgeNodeService;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/knowledgeNode")
@RequiredArgsConstructor
public class KnowledgeNodeController {

    private final KnowledgeNodeService knowledgeNodeService;

    @PostMapping
    public R<KnowledgeNodeCreateVO> createKnowledgeNode(@RequestBody KnowledgeNodeCreateDTO dto) {
        return R.ok(knowledgeNodeService.createKnowledgeNode(dto));
    }

    @GetMapping("/subjects")
    public R<List<KnowledgeNodeVO>> listSubjects(@RequestParam String stage) {
        return R.ok(knowledgeNodeService.listSubjects(stage));
    }

    @GetMapping("/chapters")
    public R<List<KnowledgeNodeVO>> listChapters(@RequestParam String stage, @RequestParam String subject) {
        return R.ok(knowledgeNodeService.listChapters(stage, subject));
    }

    @GetMapping("/points")
    public R<List<KnowledgeNodeVO>> listKnowledgePoints(@RequestParam String stage,
                                                        @RequestParam String subject,
                                                        @RequestParam String chapter) {
        return R.ok(knowledgeNodeService.listKnowledgePoints(stage, subject, chapter));
    }

    @PutMapping("/{id}")
    public R<String> updateKnowledgeNode(@PathVariable Long id, @RequestBody KnowledgeNodeUpdateDTO dto) {
        knowledgeNodeService.updateKnowledgeNode(id, dto);
        return R.ok("知识点修改成功！");
    }

    @DeleteMapping("/{id}")
    public R<String> deleteKnowledgeNode(@PathVariable Long id) {
        knowledgeNodeService.deleteKnowledgeNode(id);
        return R.ok("知识点删除成功！");
    }

}
