<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { pageTodayReview, reviewWrongQuestion } from '@/api/wrongQuestion'
import type { ReviewResult, WrongQuestionListVO } from '@/types/api'

const loading = ref(false)
const list = ref<WrongQuestionListVO[]>([])
/** 正在提交的题目 id，按题禁用按钮，避免重复点击 */
const submittingIds = ref<Set<number>>(new Set())

async function load() {
  loading.value = true
  try {
    // 一次把今日待复习全部取回，避免答完一题才显示下一题
    const page = await pageTodayReview(1, 100)
    list.value = page.records
  } finally {
    loading.value = false
  }
}

async function submit(item: WrongQuestionListVO, result: ReviewResult) {
  if (submittingIds.value.has(item.id)) return
  submittingIds.value.add(item.id)

  try {
    const r = await reviewWrongQuestion(item.id, { result })

    // 后端算好的结果，直接展示
    const tip =
      r.result === 'REMEMBER'
        ? `记住了，${r.intervalDays} 天后再复习`
        : r.result === 'VAGUE'
          ? `还有点模糊，${r.intervalDays} 天后再见`
          : '没关系，明天再来一次'
    ElMessage.success(tip)

    // 只移除已作答的那一题，其余题目保持展示
    list.value = list.value.filter((q) => q.id !== item.id)
  } catch {
    // 失败不移除，用户可以重试
  } finally {
    submittingIds.value.delete(item.id)
  }
}

onMounted(load)
</script>

<template>
  <div v-loading="loading" class="page-card">
    <div class="bar">
      <span class="label">今日待复习</span>
      <el-tag type="warning" effect="plain">{{ list.length }} 题</el-tag>
    </div>

    <template v-if="list.length">
      <div v-for="item in list" :key="item.id" class="review-item">
        <div class="q">{{ item.content }}</div>
        <div class="meta">
          <el-tag size="small" type="info">{{ item.subject || '未分类' }}</el-tag>
          <el-tag size="small" type="info">{{ item.questionType }}</el-tag>
        </div>

        <div class="btns">
          <el-button
            type="danger"
            plain
            :loading="submittingIds.has(item.id)"
            @click="submit(item, 'FORGET')"
          >
            忘了
          </el-button>
          <el-button
            type="warning"
            plain
            :loading="submittingIds.has(item.id)"
            @click="submit(item, 'VAGUE')"
          >
            有点模糊
          </el-button>
          <el-button
            type="success"
            :loading="submittingIds.has(item.id)"
            @click="submit(item, 'REMEMBER')"
          >
            记住了
          </el-button>
        </div>
      </div>
    </template>

    <el-empty v-else-if="!loading" description="今天的复习都完成了，休息一下吧" />
  </div>
</template>

<style scoped>
.bar { display: flex; align-items: center; gap: 10px; margin-bottom: 18px; }
.label { font-size: 15px; font-weight: 600; }
.review-item {
  border: 1px solid #ebeef5;
  border-radius: 10px;
  padding: 18px 20px;
  margin-bottom: 16px;
  background: #fff;
}
.review-item:last-child { margin-bottom: 0; }
.q {
  font-size: 15px;
  line-height: 1.9;
  white-space: pre-wrap;
}
.meta { display: flex; gap: 6px; margin-top: 10px; }
.btns { display: flex; justify-content: flex-end; gap: 10px; margin-top: 16px; }
</style>