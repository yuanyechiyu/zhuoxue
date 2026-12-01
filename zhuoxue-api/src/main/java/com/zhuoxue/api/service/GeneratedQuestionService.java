package com.zhuoxue.api.service;

import com.zhuoxue.api.common.PageResult;
import com.zhuoxue.api.model.dto.GeneratedQuestionQueryDTO;
import com.zhuoxue.api.model.dto.GeneratedQuestionSaveDTO;
import com.zhuoxue.api.model.dto.GeneratedQuestionUpdateDTO;
import com.zhuoxue.api.model.vo.GeneratedQuestionVO;

public interface GeneratedQuestionService {
    GeneratedQuestionVO generateQuestionByWrong(String id);

    /** 保存用户确认后的生成题 */
    GeneratedQuestionVO saveGeneratedQuestion(GeneratedQuestionSaveDTO saveDTO);

    /** 按知识点出题：只生成不入库，用户确认后再调 saveGeneratedQuestion */
    GeneratedQuestionVO generateQuestionByKnowledge(String id, String questionType, Integer difficulty);

    PageResult<GeneratedQuestionVO> pageGeneratedQuestions(GeneratedQuestionQueryDTO query);

    GeneratedQuestionVO getGeneratedQuestion(Long id);

    void updateGeneratedQuestion(Long id, GeneratedQuestionUpdateDTO updateDTO);

    void deleteGeneratedQuestion(Long id);
}
