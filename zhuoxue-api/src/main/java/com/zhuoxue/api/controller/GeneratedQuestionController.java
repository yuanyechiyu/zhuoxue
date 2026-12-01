package com.zhuoxue.api.controller;

import com.zhuoxue.api.common.PageResult;
import com.zhuoxue.api.common.R;
import com.zhuoxue.api.model.dto.GeneratedQuestionQueryDTO;
import com.zhuoxue.api.model.dto.GeneratedQuestionSaveDTO;
import com.zhuoxue.api.model.dto.GeneratedQuestionUpdateDTO;
import com.zhuoxue.api.model.vo.GeneratedQuestionVO;
import com.zhuoxue.api.service.GeneratedQuestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/generate")
@RequiredArgsConstructor
public class GeneratedQuestionController {

    private final GeneratedQuestionService generatedQuestionService;

    @PostMapping("/fromWrongQuestion/{id}")
    public R<GeneratedQuestionVO> generateQuestionByWrong(@PathVariable String id) {
        return R.ok(generatedQuestionService.generateQuestionByWrong(id));
    }

    /** 用户确认后保存生成题 */
    @PostMapping("/save")
    public R<GeneratedQuestionVO> saveGeneratedQuestion(@RequestBody GeneratedQuestionSaveDTO saveDTO) {
        return R.ok(generatedQuestionService.saveGeneratedQuestion(saveDTO));
    }

    /** 按知识点随机出题（只生成不入库），可指定题型与难度 */
    @PostMapping("/fromKnowledgeNode/{id}")
    public R<GeneratedQuestionVO> generateQuestionByKnowledge(@PathVariable String id,
                                                              @RequestParam(required = false) String questionType,
                                                              @RequestParam(required = false) Integer difficulty) {
        return R.ok(generatedQuestionService.generateQuestionByKnowledge(id, questionType, difficulty));
    }

    /** 分页查询当前用户生成过的题目 */
    @GetMapping
    public R<PageResult<GeneratedQuestionVO>> pageGeneratedQuestions(GeneratedQuestionQueryDTO query) {
        return R.ok(generatedQuestionService.pageGeneratedQuestions(query));
    }

    /** 查询生成题目详情 */
    @GetMapping("/{id}")
    public R<GeneratedQuestionVO> getGeneratedQuestion(@PathVariable Long id) {
        return R.ok(generatedQuestionService.getGeneratedQuestion(id));
    }

    /** 修改生成题目（传了才改） */
    @PutMapping("/{id}")
    public R<String> updateGeneratedQuestion(@PathVariable Long id,
                                             @RequestBody GeneratedQuestionUpdateDTO updateDTO) {
        generatedQuestionService.updateGeneratedQuestion(id, updateDTO);
        return R.ok("修改成功！");
    }

    /** 删除生成题目 */
    @DeleteMapping("/{id}")
    public R<String> deleteGeneratedQuestion(@PathVariable Long id) {
        generatedQuestionService.deleteGeneratedQuestion(id);
        return R.ok("删除成功！");
    }
}
