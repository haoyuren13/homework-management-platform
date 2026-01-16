<template>
  <div>
    <div style="margin: 10px 0">
      <el-input style="width: 200px" placeholder="请输入名称" suffix-icon="el-icon-search" v-model="name"></el-input>
      <br><br>
      <el-button class="ml-5" type="primary" @click="load"> 搜索</el-button>
      <el-button type="warning" @click="reset"> 重置</el-button>
      <el-button type="info" @click="exportExcel"> 导出Excel</el-button>
      <el-button type="success" @click="showGradeAnalysis" :disabled="multipleSelection.length === 0"> AI成绩分析（选中）</el-button>
      <el-button type="success" @click="showAllGradeAnalysis"> AI成绩分析（全部）</el-button>
    </div>
    <el-table :data="tableData" border stripe :header-cell-class-name="'headerBg'"
      @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55"></el-table-column>
      <el-table-column prop="id" label="ID"></el-table-column>
      <el-table-column prop="studentId" label="学生id"></el-table-column>
      <el-table-column prop="student" label="学生姓名"></el-table-column>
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

      <el-table-column label="操作" width="340" fixed="right">
        <template slot-scope="scope">
          <el-button type="primary" @click="download(scope.row.url)"> 下载附件</el-button>
          <el-button type="success" @click="handleEdit(scope.row)"> 查看 </el-button>
        </template>
      </el-table-column>
    </el-table>

    <div style="padding: 10px 0">
      <el-pagination @size-change="handleSizeChange" @current-change="handleCurrentChange" :current-page="pageNum"
        :page-sizes="[2, 5, 10, 20]" :page-size="pageSize" layout="total, sizes, prev, pager, next, jumper"
        :total="total">
      </el-pagination>
    </div>

    <el-dialog title="查看作业" :visible.sync="dialogFormVisible" width="60%">
      <el-form label-width="80px" size="small" ref="form">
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
          <el-input v-model="form.an1" type="textarea" rows="10" autocomplete="off" disabled></el-input>
        </el-form-item>
      </el-form>

      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="save"> 确 定</el-button>
      </div>
    </el-dialog>

    <!-- AI成绩分析弹窗 -->
    <el-dialog title="AI成绩分析" :visible.sync="gradeAnalysisVisible" width="60%">
      <el-form label-width="100px" ref="gradeAnalysisForm">
        <el-form-item label="分析提示词">
          <el-input type="textarea" rows="6" v-model="gradeAnalysisForm.prompt" placeholder="请输入分析提示词，例如：请对本次作业成绩进行详细分析，重点关注学生的学习情况和存在的问题"></el-input>
        </el-form-item>
        <el-form-item label="分析类型">
          <el-select v-model="gradeAnalysisForm.analysisType" placeholder="请选择分析类型">
            <el-option label="整体分析" value="overall"></el-option>
            <el-option label="详细分析" value="detailed"></el-option>
            <el-option label="对比分析" value="comparative"></el-option>
            <el-option label="个性化分析" value="personalized"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="选中数量">
          <el-input v-model="multipleSelection.length" disabled></el-input>
        </el-form-item>
      </el-form>

      <div slot="footer" class="dialog-footer">
        <el-button type="success" @click="confirmGradeAnalysis"> 开始分析</el-button>
        <el-button type="danger" @click="cancelGradeAnalysis"> 取消</el-button>
      </div>
    </el-dialog>

    <!-- AI分析结果弹窗 -->
    <el-dialog title="成绩分析结果" :visible.sync="analysisResultVisible" width="80%">
      <el-card>
        <div v-html="analysisResult" class="analysis-result"></div>
      </el-card>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="analysisResultVisible = false"> 关闭</el-button>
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
      // AI成绩分析相关数据
      gradeAnalysisVisible: false,
      analysisResultVisible: false,
      gradeAnalysisForm: {
        prompt: '',
        analysisType: 'overall'
      },
      analysisResult: ''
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
          lookFlag: true,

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
    save() {
      this.dialogFormVisible = false

    },
    download(url) {
      window.open(this.$store.state.baseApi + url)
    },
    // 导出Excel
    exportExcel() {
      window.open(this.$store.state.baseApi + "/student-file/export-excel")
    },
    // 显示AI成绩分析弹窗（选中作业）
    showGradeAnalysis() {
      this.gradeAnalysisVisible = true
    },
    // 显示AI成绩分析弹窗（所有作业）
    showAllGradeAnalysis() {
      // 设置默认提示词，聚焦于统计分析
      this.gradeAnalysisForm.prompt = "请对所有已批改的作业成绩进行全面的统计分析，包括：1. 整体成绩分布和平均分；2. 优秀、良好、及格、不及格的比例统计；3. 学生成绩排名；4. 常见问题总结；5. 改进建议。请使用专业的统计术语和清晰的结构进行分析。"
      this.gradeAnalysisVisible = true
    },
    // 确认AI成绩分析
    confirmGradeAnalysis() {
      if (!this.gradeAnalysisForm.prompt) {
        this.$message.error("请输入分析提示词")
        return
      }
      
      // 如果multipleSelection为空，表示分析所有作业
      const ids = this.multipleSelection.length > 0 ? this.multipleSelection.map(item => item.id) : []
      
      this.request.post("/student-file/analyze-grades", {
        ids: ids,
        prompt: this.gradeAnalysisForm.prompt,
        analysisType: this.gradeAnalysisForm.analysisType
      }).then(res => {
        if (res.code === '200') {
          this.$message.success("分析成功")
          this.analysisResult = res.data
          this.gradeAnalysisVisible = false
          this.analysisResultVisible = true
        } else {
          this.$message.error("分析失败")
        }
      }).catch(error => {
        this.$message.error("分析出错：" + error.message)
      })
    },
    // 取消AI成绩分析
    cancelGradeAnalysis() {
      this.gradeAnalysisVisible = false
      this.gradeAnalysisForm.prompt = ''
      this.gradeAnalysisForm.analysisType = 'overall'
    },
  }
}
</script>

<style scoped>
.analysis-result {
  font-size: 14px;
  line-height: 1.8;
  white-space: pre-wrap;
}

.analysis-result h1, .analysis-result h2, .analysis-result h3 {
  margin-top: 20px;
  margin-bottom: 10px;
  font-weight: bold;
}

.analysis-result h1 {
  font-size: 20px;
}

.analysis-result h2 {
  font-size: 18px;
}

.analysis-result h3 {
  font-size: 16px;
}

.analysis-result p {
  margin-bottom: 10px;
}

.analysis-result ul, .analysis-result ol {
  margin-left: 20px;
  margin-bottom: 10px;
}

.analysis-result li {
  margin-bottom: 5px;
}
</style>
