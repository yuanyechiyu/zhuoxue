from pydantic import BaseModel, ConfigDict, Field, AliasChoices


class AnalyzeRequest(BaseModel):
    model_config = ConfigDict(populate_by_name=True)
    user_id: int = Field(..., gt=0, description="用户ID",alias="userId")
    question_type: str | None = Field(default=None, description="题目类型",alias="questionType")
    stage: str = Field(..., min_length=1, description="用户学段", )
    subject: str | None = Field(default=None,  description="学科",alias="subject")
    chapter: str | None = Field(default=None, description="章节",alias="chapter")
    knowledge_point: str | None = Field(default=None, description="知识点",alias="knowledgePoint")
    correct_answer: str | None = Field(default=None, description="正确答案", alias="correctAnswer")
    error_reason: str | None = Field(default=None, description="错误原因", alias="errorReason")
    content: str = Field(..., min_length=1, description="题目内容")
    my_answer: str | None = Field(default=None,alias="myAnswer")

class AnalyzeResponse(BaseModel):
    stage: str = "未知"
    subject: str = "未知"
    chapter: str = "未知"
    knowledgePoint: str = "未知"
    questionType: str = "其他"
    difficulty: int = 3
    correctAnswer: str = ""
    errorReason: str = ""
    aiAnalysis: str = ""
    aiSolution: str = ""