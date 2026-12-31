<script setup>
import { onLoad, onShow } from '@dcloudio/uni-app'
import { ref } from 'vue'
import { api } from '../services/api'
import { notifyError, requireSession } from '../services/format'

const voteId = ref('')
const vote = ref(null)
const selected = ref([])
const result = ref(null)
const voted = ref(false)

onLoad(options => { voteId.value = options.voteId || '' })
onShow(load)

async function load() {
  if (!voteId.value || !requireSession()) return
  try {
    vote.value = await api.get(`/votes/${encodeURIComponent(voteId.value)}`)
    selected.value = await api.get(`/votes/${encodeURIComponent(voteId.value)}/ballots/mine`) || []
    voted.value = selected.value.length > 0
    if (voted.value || isVotingEnded()) await loadResults()
    else result.value = null
  } catch (error) { notifyError(error) }
}

function select(id) {
  if (!vote.value || voted.value || isVotingEnded()) return
  if (vote.value.selectionMode === 'SINGLE') selected.value = [id]
  else selected.value = selected.value.includes(id)
    ? selected.value.filter(value => value !== id)
    : [...selected.value, id]
}

function isVotingEnded() {
  return vote.value?.status === 'CLOSED'
    || Boolean(vote.value?.endsAt && new Date(vote.value.endsAt).getTime() <= Date.now())
}

async function castVote() {
  if (!selected.value.length) return uni.showToast({ title: '请先选择选项', icon: 'none' })
  try {
    await api.post(`/votes/${encodeURIComponent(voteId.value)}/ballots`, { optionIds: selected.value })
    voted.value = true
    await loadResults()
    uni.showToast({ title: '投票成功', icon: 'success' })
  } catch (error) { notifyError(error) }
}

async function loadResults() {
  try { result.value = await api.get(`/votes/${encodeURIComponent(voteId.value)}/results`) }
  catch (error) { notifyError(error) }
}
</script>

<template>
  <WebPageShell>
  <view class="app-shell vote-detail">
    <view v-if="vote">
      <view class="eyebrow">VOTE · {{ vote.selectionMode === 'MULTIPLE' ? 'MULTIPLE CHOICE' : 'SINGLE CHOICE' }}</view>
      <text class="display-title">{{ vote.title }}</text>
      <view class="option-list">
        <view v-for="option in vote.options || []" :key="option.id" data-testid="vote-option" :class="['surface', 'option', { selected: selected.includes(option.id) }]" @tap="select(option.id)">
          <text class="selector">{{ selected.includes(option.id) ? '✓' : '' }}</text><text class="option-name">{{ option.content }}</text>
            <text v-if="result?.options?.length" class="percentage">{{ result.options?.find(item => item.optionId === option.id)?.percentage || 0 }}%</text>
        </view>
      </view>
        <button v-if="vote.status === 'OPEN' && !voted && !isVotingEnded()" data-testid="vote-submit" class="primary-button" @tap="castVote">确认投票</button>
        <button v-if="vote.status === 'CLOSED' || voted || isVotingEnded()" data-testid="vote-results" class="secondary-button results-button" @tap="loadResults">查看结果</button>
        <view v-if="result?.options?.length" class="surface total-card">共有 {{ result.totalVoters }} 人参与</view>
    </view>
    <view v-else class="loading">正在载入投票…</view>
  </view>
  </WebPageShell>
</template>

<style lang="scss" scoped>
.vote-detail { padding-top: 42rpx; }
.display-title { line-height: 1.3; }
.option-list { display: flex; flex-direction: column; gap: 12rpx; margin: 26rpx 0 20rpx; }
.option { display: flex; align-items: center; padding: 20rpx; }
.option.selected { border-color: #98a2ab; background: #ebeff3; }
.selector { display: flex; width: 38rpx; height: 38rpx; align-items: center; justify-content: center; margin-right: 14rpx; border: 1rpx solid #cbd0d5; border-radius: 50%; color: white; }
.selected .selector { border-color: #576470; background: #576470; }
.option-name { flex: 1; color: #4a4f54; font-size: 21rpx; }
.percentage { color: var(--secondary); font: 20rpx Georgia, serif; }
.results-button { width: 100%; margin-top: 12rpx; }
.total-card { margin-top: 14rpx; padding: 17rpx; color: #767b7f; text-align: center; font-size: 18rpx; }
.loading { padding: 42rpx; color: #8d9195; text-align: center; }
</style>
