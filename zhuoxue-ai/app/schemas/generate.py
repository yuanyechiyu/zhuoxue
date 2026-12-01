from pydantic import AliasChoices, BaseModel, ConfigDict, Field

class GenerateRequest(BaseModel):
    model_config = ConfigDict(populate_by_name=True)

    user_id: int = Field(
        alias="userId"
    )
    stage: str = Field(
        default="",
        alias="stage",
    )
    subject: str = Field(
        default="",
    )
    chapter: str = Field(
        default="",
    )
    knowledge_point: str = Field(
        default="",
        alias="knowledgePoint",
    )
    question_type: str = Field(
        default="解答题",
        alias="questionType",
    )
    difficulty: int = Field(
        default=3,
    )  # 1-5
    content: str | None = Field(
        default=None,
        alias="content",
    )

class GenerateResponse(BaseModel):
    questionType: str = "解答题"
    difficulty: int = 3
    content: str = ""
    answer: str = ""
    analysis: str = ""
    verified: int = 0
    verifyNote: str = ""