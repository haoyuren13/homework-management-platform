<template>
  <div>
    <div style="margin: 10px 0">
      <el-input style="width: 200px" placeholder="请输入名称" suffix-icon="el-icon-search" v-model="name"></el-input>
      <br><br>
      <el-button class="ml-5" type="primary" @click="load"> 搜索</el-button>
      <el-button type="warning" @click="reset"> 重置</el-button>
      <el-button type="success" @click="batchGrade" :disabled="multipleSelection.length === 0"> 批量AI批改</el-button>
      <el-button type="info" @click="exportExcel"> 导出Excel</el-button>
    </div>
    <el-table :data="tableData" border stripe :header-cell-class-name="'headerBg'"
      @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55"></el-table-column>
      <el-table-column prop="id" label="ID" width="80"></el-table-column>
      <el-table-column prop="student" label="学生姓名"></el-table-column>
      <el-table-column prop="userFileId" label="作业id"></el-table-column>
      <el-table-column prop="title" label="作业标题"></el-table-column>
      <el-table-column prop="dwc" label="发布者"></el-table-column>
      <el-table-column prop="flag" label="作业状态">
        <template slot-scope="scope">
          <div v-if="scope.row.flag == 0" style="color: blue;">审核中</div>
          <div v-if="scope.row.flag == 1" style="color: green;">通过</div>
          <div v-if="scope.row.flag == 2" style="color: red;">未通过</div>
        </template>
      </el-table-column>
      <el-table-column prop="score" label="分数">

        <template slot-scope="scope">
          {{ scope.row.score }}
          <div v-if="scope.row.score == undefined || scope.row.score == null">未评分</div>
        </template>
      </el-table-column>

      <el-table-column label="操作" width="420" fixed="right">
        <template slot-scope="scope">
          <el-button type="primary" @click="download(scope.row.url)"> 下载作答附件</el-button>
          <el-button type="success" @click="handleEdit(scope.row)"> 批改 </el-button>
        </template>
      </el-table-column>
    </el-table>

    <div style="padding: 10px 0">
      <el-pagination @size-change="handleSizeChange" @current-change="handleCurrentChange" :current-page="pageNum"
        :page-sizes="[2, 5, 10, 20]" :page-size="pageSize" layout="total, sizes, prev, pager, next, jumper"
        :total="total">
      </el-pagination>
    </div>

    <el-dialog title="批改作业" :visible.sync="dialogFormVisible" width="30%">
      <el-form label-width="80px" ref="form">
        <el-form-item label="结果">
          <el-select v-model="form.flag" placeholder="请选择">
            <el-option :key="'审核中'" :label="'审核中'" :value="0">
            </el-option>
            <el-option :key="'通过'" :label="'通过'" :value="1">
            </el-option>
            <el-option :key="1" :label="'未通过'" :value="2">
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="分数">
          <el-input v-model="form.score" autocomplete="off"></el-input>
        </el-form-item>
        <el-form-item label="作业标题">
          <el-input v-model="form.title" autocomplete="off" disabled></el-input>
        </el-form-item>
        <el-form-item label="发布者">
          <el-input v-model="form.dwc" autocomplete="off" disabled></el-input>
        </el-form-item>
        <el-form-item label="作业内容">
          <el-input type="textarea" rows="8" v-model="form.content" disabled></el-input>
        </el-form-item>
        <el-form-item label="学生姓名">
          <el-input v-model="form.student" autocomplete="off" disabled></el-input>
        </el-form-item>
        <el-form-item label="作答内容">
          <el-input type="textarea" rows="10" v-model="form.an1" autocomplete="off" disabled></el-input>
        </el-form-item>
      </el-form>

      <div slot="footer" class="dialog-footer">
        <el-button type="success" @click="save"> 批改</el-button>
        <el-button type="danger" @click="cancel"> 取消</el-button>
      </div>
    </el-dialog>

    <!-- 批量AI批改弹窗 -->
    <el-dialog title="批量AI批改" :visible.sync="batchGradeVisible" width="50%">
      <el-form label-width="100px" ref="batchGradeForm">
        <el-form-item label="批改提示词">
          <el-input type="textarea" rows="10" v-model="batchGradeForm.prompt" placeholder="请输入批改标准，例如：请严格按照作业要求批改，重点检查语法错误和逻辑正确性"></el-input>
        </el-form-item>
        <el-form-item label="选中数量">
          <el-input v-model="multipleSelection.length" disabled></el-input>
        </el-form-item>
      </el-form>

      <div slot="footer" class="dialog-footer">
        <el-button type="success" @click="confirmBatchGrade"> 开始AI批改</el-button>
        <el-button type="danger" @click="cancelBatchGrade"> 取消</el-button>
      </div>
    </el-dialog>

  </div>
</template>

<script>
export default {
  name: "Publish",
  data() {
    return {
      tableData: [],
      name: '',
      multipleSelection: [],
      pageNum: 1,
      pageSize: 10,
      total: 0,
      fileList: [],
      form: {},
      dialogFormVisible: false,
      batchGradeVisible: false,
      batchGradeForm: {
        prompt: ''
      }
    }
  },
  created() {
    this.load()
  },
  methods: {
    load() {
      this.request.get("/student-file/page", {
        params: {
          pageNum: this.pageNum,
          pageSize: this.pageSize,
          name: this.name,
          lookFlag: false,
        }
      }).then(res => {
        this.tableData = res.data.records
        this.total = res.data.total
      })

    },
    reset() {
      this.name = ""
      this.load()
    },
    handleSelectionChange(val) {
      console.log(val)
      this.multipleSelection = val
    },
    handleSizeChange(pageSize) {
      console.log(pageSize)
      this.pageSize = pageSize
      this.load()
    },
    handleCurrentChange(pageNum) {
      console.log(pageNum)
      this.pageNum = pageNum
      this.load()
    },

    handleEdit(row) {
      this.form = JSON.parse(JSON.stringify(row))
      this.dialogFormVisible = true
    },
    cancel() {
      this.dialogFormVisible = false

    },
    save() {
      this.request.post("/student-file", this.form).then(res => {
        if (res.code === '200') {
          this.$message.success("保存成功")
          this.dialogFormVisible = false
          this.load()
        } else {
          this.$message.error("保存失败")
        }
      })
    },
    download(url) {
      window.open(this.$store.state.baseApi + url)
    },
    // 批量AI批改
    batchGrade() {
      this.batchGradeVisible = true
    },
    // 确认批量AI批改
    confirmBatchGrade() {
      if (!this.batchGradeForm.prompt) {
        this.$message.error("请输入批改提示词")
        return
      }
      
      // 提取选中的作业ID
      const ids = this.multipleSelection.map(item => item.id)
      
      this.request.post("/student-file/batch-grade", {
        ids: ids,
        prompt: this.batchGradeForm.prompt
      }).then(res => {
        if (res.code === '200') {
          this.$message.success("批量批改成功")
          this.batchGradeVisible = false
          this.batchGradeForm.prompt = ''
          this.load()
        } else {
          this.$message.error("批量批改失败")
        }
      }).catch(error => {
        this.$message.error("批量批改出错：" + error.message)
      })
    },
    // 取消批量AI批改
    cancelBatchGrade() {
      this.batchGradeVisible = false
      this.batchGradeForm.prompt = ''
    },
    // 导出Excel
    exportExcel() {
      window.open(this.$store.state.baseApi + "/student-file/export-excel")
    },

  }
}
</script>

<style scoped></style>
