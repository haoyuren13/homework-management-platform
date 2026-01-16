<template>
  <div
    style="display: flex; justify-content: center; align-items: center; min-height: calc(100vh - 200px); padding: 20px;">
    <el-card style="width: 600px; box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);">
      <div slot="header" style="text-align: center; font-size: 18px; font-weight: bold;">
        个人信息设置
      </div>
      <el-form label-width="100px" size="medium">
        <!-- 头像区域 -->
        <div
          style="display: flex; flex-direction: column; align-items: center; margin-bottom: 30px; padding: 20px; background-color: #fafafa; border-radius: 8px;">
          <el-upload class="avatar-uploader" :action="$store.state.baseApi + '/file/upload'" :show-file-list="false"
            :on-success="handleAvatarSuccess">
            <div slot="default" style="position: relative;">
              <img v-if="form.avatarUrl" :src="$store.state.baseApi + form.avatarUrl" class="avatar">
              <i v-else class="el-icon-plus avatar-uploader-icon"></i>
              <div class="avatar-mask" v-if="form.avatarUrl"></div>
            </div>
            <el-button slot="trigger" type="primary" size="small" style="margin-top: 15px;">
              <i class="el-icon-upload"></i> 更换头像
            </el-button>
          </el-upload>
          <div style="margin-top: 10px; font-size: 14px; color: #606266;">
            {{ user.nickname || user.username }}
          </div>
        </div>

        <!-- 表单区域 -->
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="用户名">
              <el-input v-model="form.username" disabled autocomplete="off" placeholder="请输入用户名"></el-input>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="昵称">
              <el-input v-model="form.nickname" autocomplete="off" placeholder="请输入昵称"></el-input>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="邮箱">
              <el-input v-model="form.email" autocomplete="off" placeholder="请输入邮箱"></el-input>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="电话">
              <el-input v-model="form.phone" autocomplete="off" placeholder="请输入电话"></el-input>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="地址">
          <el-input type="textarea" v-model="form.address" autocomplete="off" :rows="3" placeholder="请输入地址"></el-input>
        </el-form-item>

        <!-- 按钮区域 -->
        <div style="text-align: center; margin-top: 30px;">
          <el-button type="primary" size="medium" @click="save" style="margin-right: 10px;">
            <i class="el-icon-check"></i> 保存修改
          </el-button>
          <el-button size="medium" @click="resetForm">
            <i class="el-icon-refresh"></i> 重置
          </el-button>
        </div>
      </el-form>
    </el-card>
  </div>
</template>

<script>
export default {
  name: "Person",
  data() {
    return {
      form: {},
      user: localStorage.getItem("user") ? JSON.parse(localStorage.getItem("user")) : {}
    }
  },
  created() {
    this.getUser().then(res => {
      console.log(res)
      this.form = res
    })
  },
  methods: {
    async getUser() {
      return (await this.request.get("/user/username/" + this.user.username)).data
    },
    save() {
      this.request.post("/user", this.form).then(res => {
        if (res.code === '200') {
          this.$message.success("保存成功")

          // 触发父级更新User的方法
          this.$emit("refreshUser")

          // 更新浏览器存储的用户信息
          this.getUser().then(res => {
            res.token = JSON.parse(localStorage.getItem("user")).token
            localStorage.setItem("user", JSON.stringify(res))
          })

        } else {
          this.$message.error("保存失败")
        }
      })
    },
    resetForm() {
      this.getUser().then(res => {
        this.form = res
      })
      this.$message.info("已重置为原始数据")
    },
    handleAvatarSuccess(res) {
      this.form.avatarUrl = res
      this.$message.success("头像上传成功")
    }
  }
}
</script>

<style scoped>
/* 整体布局 */
.el-card {
  border-radius: 12px;
  overflow: hidden;
}

/* 头像区域 */
.avatar-uploader {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.avatar-uploader .el-upload {
  border: none;
  padding: 0;
  cursor: pointer;
  position: relative;
  overflow: visible;
  background: transparent;
}

.avatar-uploader .el-upload:hover {
  border-color: transparent;
}

.avatar-uploader-icon {
  font-size: 48px;
  color: #c0c4cc;
  width: 150px;
  height: 150px;
  line-height: 150px;
  text-align: center;
  background-color: #f5f7fa;
  border-radius: 50%;
  transition: all 0.3s ease;
}

.avatar-uploader-icon:hover {
  background-color: #ecf5ff;
  color: #409eff;
  transform: scale(1.05);
}

.avatar {
  width: 150px;
  height: 150px;
  display: block;
  border-radius: 50%;
  border: 3px solid #fff;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
  transition: all 0.3s ease;
  object-fit: cover;
}

.avatar:hover {
  transform: scale(1.05);
  box-shadow: 0 4px 16px 0 rgba(0, 0, 0, 0.15);
}

.avatar-mask {
  position: absolute;
  top: 0;
  left: 0;
  width: 150px;
  height: 150px;
  border-radius: 50%;
  background-color: rgba(0, 0, 0, 0.1);
  opacity: 0;
  transition: all 0.3s ease;
}

.avatar-uploader .el-upload:hover .avatar-mask {
  opacity: 1;
}

/* 表单样式 */
.el-form-item {
  margin-bottom: 20px;
}

.el-input__inner,
.el-textarea__inner {
  border-radius: 6px;
  transition: all 0.3s ease;
}

.el-input__inner:focus,
.el-textarea__inner:focus {
  border-color: #409eff;
  box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.2);
}

/* 按钮样式 */
.el-button {
  border-radius: 6px;
  font-weight: 500;
  transition: all 0.3s ease;
}

.el-button--primary {
  background-color: #409eff;
  border-color: #409eff;
}

.el-button--primary:hover {
  background-color: #66b1ff;
  border-color: #66b1ff;
  transform: translateY(-1px);
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.3);
}

/* 响应式设计 */
@media (max-width: 768px) {
  .el-card {
    width: 100% !important;
    margin: 10px;
  }

  .el-row {
    flex-direction: column;
  }

  .el-col {
    width: 100% !important;
    margin-bottom: 10px;
  }
}
</style>
