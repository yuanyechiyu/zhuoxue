package com.zhuoxue.api.service;

import com.zhuoxue.api.model.dto.KnowledgeNodeCreateDTO;
import com.zhuoxue.api.model.dto.KnowledgeNodeUpdateDTO;
import com.zhuoxue.api.model.vo.KnowledgeNodeCreateVO;
import com.zhuoxue.api.model.vo.KnowledgeNodeVO;

import java.util.List;

public interface KnowledgeNodeService {

    KnowledgeNodeCreateVO createKnowledgeNode(KnowledgeNodeCreateDTO dto);

    List<KnowledgeNodeVO> listSubjects(String stage);

    List<KnowledgeNodeVO> listChapters(String stage, String subject);

    List<KnowledgeNodeVO> listKnowledgePoints(String stage, String subject, String chapter);

    void updateKnowledgeNode(Long id, KnowledgeNodeUpdateDTO dto);

    void deleteKnowledgeNode(Long id);
}
