<template>
  <div class="issue-page">
    <div class="stats-bar">
      <el-card shadow="hover" @click="filterByStatus('')">总工单: {{ stats.totalCount }}</el-card>
      <el-card shadow="hover">未关闭: {{ stats.unclosedCount }}</el-card>
      <el-card v-for="(cnt, st) in stats.byStatus" :key="st" shadow="hover" @click="filterByStatus(st)">
        {{ st }}: {{ cnt }}
      </el-card>
      <el-tag v-for="(cnt, sev) in stats.bySeverity" :key="sev" class="sev-tag">{{ sev }}: {{ cnt }}</el-tag>
    </div>

    <el-form :inline="true" :model="query" class="filter-form">
      <el-form-item label="状态">
        <el-select v-model="query.status" clearable placeholder="全部状态">
          <el-option v-for="s in ['OPEN','IN_PROGRESS','RESOLVED','CLOSED']" :key="s" :label="s" :value="s" />
        </el-select>
      </el-form-item>
      <el-form-item label="严重程度">
        <el-select v-model="query.severity" clearable placeholder="全部等级">
          <el-option v-for="p in ['P0','P1','P2','P3']" :key="p" :label="p" :value="p" />
        </el-select>
      </el-form-item>
      <el-form-item label="分类">
        <el-select v-model="query.category" clearable placeholder="全部分类">
          <el-option v-for="c in ['BUG','CONSULT','PERFORMANCE','REQUIREMENT','DEPLOYMENT']" :key="c" :label="c" :value="c" />
        </el-select>
      </el-form-item>
      <el-form-item label="关键字">
        <el-input v-model="query.keyword" clearable placeholder="搜索工单标题" />
      </el-form-item>
      <el-button type="primary" @click="loadData">查询</el-button>
      <el-button type="success" @click="showCreate = true">新建客户问题</el-button>
    </el-form>

    <el-table :data="records" border stripe>
      <el-table-column prop="issueNo" label="工单号" width="170" />
      <el-table-column prop="title" label="问题标题" min-width="220" />
      <el-table-column prop="category" label="分类" width="130" />
      <el-table-column prop="severity" label="严重程度" width="100" />
      <el-table-column prop="status" label="状态" width="130" />
      <el-table-column prop="createdAt" label="创建时间" width="180" />
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button link type="primary" @click="$router.push(`/issues/${row.id}`)">详情与处理</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-model:current-page="query.page"
      v-model:page-size="query.size"
      :total="total"
      layout="total, prev, pager, next"
      @current-change="loadData"
    />
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue';
import { issueApi, type IssueItem } from '../api/issue';

const records = ref<IssueItem[]>([]);
const total = ref(0);
const showCreate = ref(false);
const query = reactive({ status: '', severity: '', category: '', keyword: '', page: 1, size: 10 });
const stats = reactive({ totalCount: 0, unclosedCount: 0, byStatus: {}, bySeverity: {} });

async function loadData() {
  const [pageRes, statsRes] = await Promise.all([issueApi.page(query), issueApi.stats()]);
  records.value = pageRes.data.data.records;
  total.value = pageRes.data.data.total;
  Object.assign(stats, statsRes.data.data);
}

function filterByStatus(st: string) {
  query.status = st;
  query.page = 1;
  loadData();
}

onMounted(loadData);
</script>
