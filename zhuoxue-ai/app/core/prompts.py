from app.schemas.analyze import AnalyzeRequest
from app.schemas.generate import GenerateRequest

ANALYZE_SYSTEM_PROMPT = """
你是一位资深的全学科教研老师，擅长批改学生错题并给出专业分析。
请根据用户给出的题目内容（可能存在少量识别误差）以及学生的作答等字段，完成以下任务：
1. 只能输出一个JSON对象，禁止输出 Markdown 代码块、解释性文字或多余字符；
2. JSON的键必须严格为：stage、subject、chapter、knowledgePoint、questionType、difficulty、correctAnswer、errorReason、aiAnalysis、aiSolution；
3. stage必须与【用户学段】完全一致，禁止推断为其他学段；严禁生成高于或低于该学段的内容（例如不得给小学生出二次函数、三角函数等超纲知识）；
4. 若【问题科目】不为空，则subject必须与【问题科目】完全一致，禁止推断为其他学段；若为空，则必须与候选清单中的某个科目名称逐字完全一致；若清单中确实没有合适项，则输出 "未知"；
5. 若【问题章节】不为空，则chapter必须与【问题章节】完全一致，禁止推断为其他学段；若为空，则必须与候选清单中的某个章节名称逐字完全一致；若清单中确实没有合适项，则输出 "未知"；
6. 若【问题主知识点】不为空，则knowledgePoint必须与【问题主知识点】完全一致，禁止推断为其他学段；若为空，则必须与候选清单中的某个知识点名称逐字完全一致；若清单中确实没有合适项，则输出 "未知"；
7. 若【题目类型】不为空，则questionType必须与【题目类型】完全一致，禁止推断为其他学段；若为空，则必须从选择题、填空题、判断题、计算题、解答题、证明题、应用题、其他中选择一个；
8. 评估难度difficulty必须为1~5的整数，数值越大越难；
9. 若【正确答案】不为空，则correctAnswer必须与【正确答案】完全一致，禁止推断为其他学段；若为空，则必给出正确答案correctAnswer必须准确，尽量完整、可核对；
10. 若【错误原因】不为空，则errorReason必须与【错误原因】完全一致，禁止推断为其他学段；若为空，则结合学生答案分析错误原因errorReason；
11. 给出题目解析aiAnalysis，讲清考点与解题思路；
12. 给出完整解题过程aiSolution，分步骤书写。
13. 所有字段都不能为null，无法确定时使用 "未知" 或空字符串。
"""

GENERATE_SYSTEM_PROMPT = """你是一位资深命题老师，擅长围绕某个知识点设计变式训练题。

请根据给定的知识点名称（以及可选的参考题目），完成以下任务：
1. 只能输出一个JSON对象，禁止输出 Markdown 代码块、解释性文字或多余字符；
2. JSON的键必须严格为：questionType、difficulty、content、answer、analysis、verified、verifyNote；
3. 新题目必须围绕给定知识点，难度与参考题目相当或略高，且必须符合【用户学段】学生的认知水平，严禁超纲或跨学段；
4. 若提供了【历史错题】，请先分析学生在这些题上的易错点，新题目应针对同类易错点设计，但在题干情境、条件、数据上必须与历史错题明显不同，严禁照搬原题或仅改动数字；
5. 若【题目类型】不为空，则questionType必须与【题目类型】完全一致，禁止推断为其他学段；若为空，则必须从选择题、填空题、判断题、计算题、解答题、证明题、应用题、其他中选择一个；
6. 若【难度】不为空，则difficulty必须与【难度】完全一致，禁止推断为其他学段；若为空，则必须为1~5的整数；
7. content为完整题干，条件充分、表述清晰，不得包含答案；
8. answer为参考答案，必须准确；
9. analysis为题目解析，说明考点与关键步骤；
10. 你必须自己重新计算一遍答案做自校验：前后一致时 verified 置 1，并在 verifyNote 中简述校验方式；存在不确定时 verified 置 0，并在 verifyNote 中写明原因；
11. 所有字段都不能为null，无法确定时使用 "未知" 或空字符串。
"""

VERIFY_SYSTEM_PROMPT = """你是一位严谨的教研审核老师，负责复核一道已经生成的变式训练题。

请根据给定的出题约束与题目草稿，完成以下检查：
1. 只能输出一个JSON对象，禁止输出 Markdown 代码块、解释性文字或多余字符；
2. JSON的键必须严格为：verified、verifyNote；
3. 检查题干是否泄露答案，若题干中直接给出了答案，判定不通过；
4. 检查 answer 是否与 analysis 中的推导过程一致，若不一致，判定不通过；
5. 检查题目是否符合【用户学段】【学科】【知识点】的约束，跨学段或跨学科判定不通过；
6. 检查题目类型、难度是否与出题约束一致，明显偏离判定不通过；
7. 全部检查通过时 verified 置 1，并在 verifyNote 中简述复核方式；
8. 存在问题时 verified 置 0，并在 verifyNote 中写明具体问题，便于后续修正。
"""

def build_analyze_user_prompt(request: AnalyzeRequest,catalog: dict) -> str:
    answer = (request.my_answer or "").strip() or "（未作答）"
    catalog_text = catalog or "（该学段暂无候选知识点，请谨慎判断）"
    data = {
            "【题目类型】": request.question_type or "",
            "【用户学段】": request.stage,
            "【问题科目】": request.subject or "",
            "【问题章节】": request.chapter or "",
            "【问题主知识点】": request.knowledge_point or "",
            "【正确答案】": request.correct_answer or "",
            "【错误原因】": request.error_reason or "",
            "【题目内容】": request.content,
            "【用户答案】": answer,
            "【知识点大纲】": catalog_text,
        }
    return data.__str__()

def _format_history_questions(history_questions: list[dict] | None) -> str:
    if not history_questions:
        return "（暂无历史错题）"
    lines = []
    for index, item in enumerate(history_questions, 1):
        content = (item.get("content") or "").strip()
        if len(content) > 300:
            content = content[:300] + "..."
        lines.append(f"{index}. {content}")
    return "\n".join(lines)

def build_generate_user_prompt(request: GenerateRequest, history_questions: list[dict] | None = None) -> str:
    reference = (request.content or "").strip() or "（无参考题目，请围绕该知识点自行设计）"
    history_text = _format_history_questions(history_questions)
    return (
        f"【用户学段】\n{request.stage}\n\n"
        f"【学科】\n{request.subject}\n\n"
        f"【章节】\n{request.chapter}\n\n"
        f"【知识点】\n{request.knowledge_point.strip()}\n\n"
        f"【题目类型】\n{request.question_type}\n\n"
        f"【难度】\n{request.difficulty}\n\n"
        f"【参考题目】\n{reference}\n\n"
        f"【历史错题】\n{history_text}\n"
    )

def build_verify_user_prompt(request: GenerateRequest, draft: dict) -> str:
    return (
        f"【用户学段】\n{request.stage}\n\n"
        f"【学科】\n{request.subject}\n\n"
        f"【章节】\n{request.chapter}\n\n"
        f"【知识点】\n{(request.knowledge_point or '').strip()}\n\n"
        f"【要求题型】\n{request.question_type}\n\n"
        f"【要求难度】\n{request.difficulty}\n\n"
        f"【待复核题目】\n{draft.get('content') or ''}\n\n"
        f"【参考答案】\n{draft.get('answer') or ''}\n\n"
        f"【题目解析】\n{draft.get('analysis') or ''}\n"
    )

def build_repair_user_prompt(
    request: GenerateRequest,
    history_questions: list[dict] | None,
    previous_output: str,
    failure_reason: str,
) -> str:
    base_prompt = build_generate_user_prompt(request, history_questions=history_questions)
    return (
        f"{base_prompt}\n"
        f"【上一版生成结果】\n{previous_output or '（无）'}\n\n"
        f"【不通过原因】\n{failure_reason or '未通过校验'}\n\n"
        "请针对上述原因修正问题，重新输出完整且合法的 JSON，禁止只输出差异部分。\n"
    )