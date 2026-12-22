<template>
  <div class="admin-company-management">
    <el-card class="company-card" shadow="never">

      <div class="search-bar">
        <el-row :gutter="16">
          <el-col :xs="24" :sm="8" :md="6" class="mb-10">
            <el-input v-model="searchQuery" placeholder="公司名称" clearable @clear="handleSearch"
              @keyup.enter="handleSearch">
              <template #append>
                <el-button @click="handleSearch">
                  搜索
                </el-button>
              </template>
            </el-input>
          </el-col>
          <el-col :xs="24" :sm="16" :md="18" class="button-group">
            <div class="flex-grow" v-if="!isMobile"></div>
            <el-button v-if="canManage" type="primary" @click="handleAddCompany">新增公司</el-button>
            <el-button @click="handleExportCompanies" :loading="exporting">导出公司</el-button>
          </el-col>
        </el-row>
      </div>

      <div class="table-container">
        <el-table :data="companies" v-loading="loading && companies.length > 0" style="width: 100%"
          :row-key="row => row.id">
          <el-table-column prop="name" label="公司名称" min-width="200" align="left" :show-overflow-tooltip="true" />
          <el-table-column prop="viewCount" label="浏览量" width="100" align="center" :show-overflow-tooltip="true">
            <template #default="scope">
              {{ scope.row.viewCount || 0 }}
            </template>
          </el-table-column>
          <el-table-column prop="commentCount" label="评论数" width="100" align="center" :show-overflow-tooltip="true">
            <template #default="scope">
              {{ scope.row.commentCount || 0 }}
            </template>
          </el-table-column>
          <el-table-column prop="createdAt" label="创建时间" width="180" align="center" :show-overflow-tooltip="true">
            <template #default="scope">
              {{ formatDateTime(scope.row.createdAt) || '-' }}
            </template>
          </el-table-column>
          <el-table-column label="操作" min-width="200" align="center" fixed="right">
            <template #default="{ row }">
              <template v-if="!canManage">
                <el-button link size="default" disabled>编辑</el-button>
                <el-button link size="default" type="danger" disabled>删除</el-button>
              </template>
              <template v-else-if="!isMobile">
                <el-button link size="default" @click="handleEditCompany(row)">编辑</el-button>
                <el-popconfirm
                  title="确定删除？"
                  confirm-button-text="确定"
                  cancel-button-text="取消"
                  @confirm="handleDeleteCompany(row)">
                  <template #reference>
                    <el-button link size="default" type="danger">删除</el-button>
                  </template>
                </el-popconfirm>
              </template>
              <template v-else>
                <el-dropdown trigger="click">
                  <el-button link size="default">更多</el-button>
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item @click="handleEditCompany(row)">编辑</el-dropdown-item>
                    </el-dropdown-menu>
                  </template>
                </el-dropdown>
                <el-popconfirm
                  title="确定删除？"
                  confirm-button-text="确定"
                  cancel-button-text="取消"
                  @confirm="handleDeleteCompany(row)">
                  <template #reference>
                    <el-button link size="default" type="danger">删除</el-button>
                  </template>
                </el-popconfirm>
              </template>
            </template>
          </el-table-column>

          <template #empty>
            <el-skeleton v-if="loading" :rows="6" animated />
            <el-empty v-else description="暂无公司数据" :image-size="120" />
          </template>
        </el-table>
      </div>

      <div class="pagination-container">
        <el-pagination v-model:current-page="currentPage" v-model:page-size="pageSize" :page-sizes="[10, 50, 100]"
          :total="total" :layout="isMobile ? 'total, prev, pager, next' : 'total, sizes, prev, pager, next, jumper'" @size-change="handleSizeChange"
          @current-change="handleCurrentChange" />
      </div>
    </el-card>

    <ResponsiveDialog v-model="showAddDialog" :title="editingCompany ? '编辑公司' : '添加公司'" :width="isMobile ? '90%' : '500px'">
      <el-form :model="companyForm" :rules="companyRules" ref="companyFormRef" :label-width="isMobile ? '60px' : '80px'" :label-position="isMobile ? 'top' : 'left'">
        <el-form-item label="公司名称" prop="name">
          <el-input v-model="companyForm.name" placeholder="请输入公司名称" />
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="showAddDialog = false">取消</el-button>
          <el-button type="primary" @click="saveCompany">确定</el-button>
        </span>
      </template>
    </ResponsiveDialog>
  </div>
</template>

<script setup>
import { ref, onMounted, reactive, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as XLSX from 'xlsx'
import { formatDateTime } from '@/utils/utils.js'
import { useIsMobile } from '@/composables/useIsMobile.js'
import ResponsiveDialog from '@/components/ResponsiveDialog.vue'
import api from '../../../services/api'
import store from '@/utils/store.js'

const loading = ref(false)
const isMobile = useIsMobile()
const canManage = computed(() => store.state.isAdmin || store.state.user?.role === 'agent')

onMounted(() => {
  loadCompanies()
})

const companies = ref([])

const searchQuery = ref('')

const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)

const showAddDialog = ref(false)
const editingCompany = ref(null)

const companyForm = reactive({
  name: ''
})

const companyRules = {
  name: [{ required: true, message: '请输入公司名称', trigger: 'blur' }]
}

const loadCompanies = async () => {
  loading.value = true
  try {
    const response = await api.admin.getCompanyList({
      page: currentPage.value,
      size: pageSize.value,
      name: searchQuery.value
    })

    if (response && response.data) {
      companies.value = response.data.records || response.data.content || []
      total.value = response.data.total || response.data.totalElements || 0
    } else {
      companies.value = []
      total.value = 0
    }
  } catch (error) {
    ElMessage.error(error.message || '加载公司数据失败，请检查网络连接')
    companies.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  currentPage.value = 1
  loadCompanies()
}

const exporting = ref(false)

const handleExportCompanies = async () => {
  if (exporting.value) return
  exporting.value = true
  try {
    // 分页接口，按 total 循环拉取全部公司（不再截断）
    const all = []
    const size = 1000
    let total = Infinity
    for (let page = 1; all.length < total; page++) {
      const response = await api.admin.getCompanyList({ page, size })
      const data = response?.data || {}
      if (typeof data.total === 'number') total = data.total
      const records = data.records || data.content || []
      if (!records.length) break
      all.push(...records)
    }
    if (all.length === 0) {
      ElMessage.warning('暂无公司数据可导出')
      return
    }
    const rows = all.map(c => ({
      'ID': c.id,
      '公司名称': c.name,
      '浏览量': c.viewCount || 0,
      '评论数': c.commentCount || 0,
      '创建时间': formatDateTime(c.createdAt) || '-'
    }))
    const ws = XLSX.utils.json_to_sheet(rows)
    const wb = XLSX.utils.book_new()
    XLSX.utils.book_append_sheet(wb, ws, '公司数据')
    XLSX.writeFile(wb, `公司数据_${new Date().toISOString().slice(0, 10)}.xlsx`)
    ElMessage.success(`已导出 ${all.length} 家公司`)
  } catch (error) {
    ElMessage.error(error.message || '导出公司数据失败，请检查网络连接')
  } finally {
    exporting.value = false
  }
}

const handleAddCompany = () => {
  showAddDialog.value = true
  editingCompany.value = null
  resetForm()
}

const handleEditCompany = (row) => {
  editingCompany.value = row
  Object.assign(companyForm, row)
  showAddDialog.value = true
}

const saveCompany = async () => {
  try {
    if (editingCompany.value) {
      const response = await api.admin.editCompany(companyForm.id, companyForm);
      if (response && response.code === 200) {
        ElMessage.success('公司更新成功');
        showAddDialog.value = false;
        loadCompanies();
      } else {
        ElMessage.error(response?.message || '保存公司失败');
      }
    } else {
      const response = await api.admin.createCompany(companyForm);
      if (response && response.code === 200) {
        ElMessage.success('公司添加成功');
        showAddDialog.value = false;
        loadCompanies();
      } else {
        ElMessage.error(response?.message || '保存公司失败');
      }
    }
  } catch (error) {
    ElMessage.error(error.message || '保存公司失败，请检查网络连接');
  }
}

const resetForm = () => {
  editingCompany.value = null
  Object.assign(companyForm, {
    name: ''
  })
}

const handleDeleteCompany = async (row) => {
  try {
    await ElMessageBox.confirm('确定删除该公司？', '确认删除', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  const response = await api.admin.deleteCompany(row.id)
  if (response && response.code === 200) {
    ElMessage.success('删除成功')
    loadCompanies()
  } else {
    ElMessage.error(response?.message || '删除失败，请重试')
  }
}

const handleSizeChange = (size) => {
  pageSize.value = size
  currentPage.value = 1
  loadCompanies()
}

const handleCurrentChange = (page) => {
  currentPage.value = page
  loadCompanies()
}

</script>

<style scoped>
.admin-company-management {
  padding: 0;
  font-family: 'SF Pro Display', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
  font-feature-settings: "ss01";
}

.company-card {
  border-radius: 6px;
  border: 1px solid #e5edf5;
  box-shadow: rgba(23, 23, 23, 0.06) 0px 3px 6px;
}

.search-bar {
  margin-bottom: 0;
  padding: 20px;
  border-bottom: 1px solid #e5edf5;
}

.mb-10 {
  margin-bottom: 10px;
}

.flex-grow {
  flex-grow: 1;
}

.table-container {
  padding: 0 20px;
}

.pagination-container {
  display: flex;
  justify-content: flex-end;
  margin-top: 0;
  padding: 16px 20px;
  border-top: 1px solid #e5edf5;
}

.button-group {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>
