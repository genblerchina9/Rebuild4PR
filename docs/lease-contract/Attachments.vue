<template>
  <div class="attachments">
    <!-- 附件列表 -->
    <div class="info-block">
      <div class="block-header">
        <h3 class="block-title">合同附件</h3>
        <div class="header-right">
          <div class="file-types-info">
            <span class="info-text"
              >支持文件类型：PDF、Word、Excel、图片(JPG/PNG)、压缩包(ZIP/RAR)，最大50MB</span
            >
          </div>
          <el-button v-if="isEditing" type="primary" @click="addAttachment">
            + 添加附件
          </el-button>
        </div>
      </div>

      <div class="attachments-list">
        <el-table
          :data="attachmentData"
          border
          style="width: 100%"
          max-height="300"
        >
          <el-table-column prop="annexName" label="附件名称" width="400">
            <template #default="{ row, $index }">
              <el-select
                v-if="isEditing"
                :model-value="row.annexName"
                placeholder="请选择附件类型"
                clearable
                style="width: 100%"
                @update:model-value="
                  val => updateAttachment($index, 'annexName', val)
                "
              >
                <el-option label="供应商信息" value="供应商信息" />
                <el-option
                  label="品牌备选清单、品牌接洽、入驻意向表"
                  value="品牌备选清单、品牌接洽、入驻意向表"
                />
                <el-option label="柜位图及物业条件" value="柜位图及物业条件" />
                <el-option label="合同文本附件上传" value="合同文本附件上传" />
                <el-option label="续签条件对照表" value="续签条件对照表" />
                <el-option
                  label="续签柜位图及物业条件"
                  value="续签柜位图及物业条件"
                />
                <el-option
                  label="续签合同文本附件上传"
                  value="续签合同文本附件上传"
                />
                <el-option label="其他文件或报告" value="其他文件或报告" />
              </el-select>
              <span v-else>{{ row.annexName || "-" }}</span>
            </template>
          </el-table-column>

          <el-table-column prop="annexDate" label="附件日期" width="140">
            <template #default="{ row, $index }">
              <el-date-picker
                v-if="isEditing"
                :model-value="row.annexDate"
                type="date"
                placeholder="选择日期"
                format="YYYY-MM-DD"
                value-format="YYYY-MM-DD"
                style="width: 100%"
                @update:model-value="
                  val => updateAttachment($index, 'annexDate', val)
                "
              />
              <span v-else>{{ row.annexDate || "-" }}</span>
            </template>
          </el-table-column>

          <el-table-column prop="fileName" label="文件名称" min-width="200">
            <template #default="{ row }">
              <span>{{ row.fileName || "未选择文件" }}</span>
            </template>
          </el-table-column>

          <el-table-column prop="fileSize" label="文件大小" width="120">
            <template #default="{ row }">
              <span>{{ formatFileSize(row.fileSize) }}</span>
            </template>
          </el-table-column>

          <el-table-column prop="uploader" label="上传人" width="100">
            <template #default="{ row }">
              <span>{{ row.uploader || "系统" }}</span>
            </template>
          </el-table-column>

          <el-table-column label="操作" width="250" align="center">
            <template #default="{ row, $index }">
              <div class="action-buttons">
                <el-upload
                  v-if="isEditing"
                  :show-file-list="false"
                  :before-upload="file => beforeUpload(file, $index)"
                  :on-change="
                    (file, fileList) => handleFileChange(file, fileList, $index)
                  "
                  :auto-upload="false"
                  action="#"
                  accept=".pdf,.doc,.docx,.xls,.xlsx,.jpg,.jpeg,.png,.zip,.rar"
                  style="display: inline-block"
                >
                  <el-button
                    type="primary"
                    size="small"
                    @click="handleButtonClick($index)"
                    >选择文件</el-button
                  >
                </el-upload>

                <el-button
                  type="success"
                  size="small"
                  :disabled="!row.filePath"
                  @click="downloadAttachment(row)"
                >
                  下载
                </el-button>

                <el-button
                  v-if="isEditing"
                  type="danger"
                  size="small"
                  @click="removeAttachment($index)"
                >
                  删除
                </el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>

        <div v-if="attachmentData.length === 0" class="empty-attachments">
          暂无附件
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";

const props = defineProps({
  attachmentData: {
    type: Array,
    default: () => []
  },
  isEditing: {
    type: Boolean,
    default: false
  },
  contractId: {
    type: [String, Number],
    default: null
  }
});

const emit = defineEmits([
  "add-attachment",
  "remove-attachment",
  "update-attachment",
  "upload-attachment"
]);

// 组件挂载时打印调试信息
console.log("🎯 附件组件已挂载，props信息:", {
  附件数据长度: props.attachmentData?.length || 0,
  是否编辑模式: props.isEditing,
  合同ID: props.contractId,
  附件数据: props.attachmentData
});

// 添加附件
const addAttachment = () => {
  console.log("🆕 添加新附件");
  const newAttachment = {
    id: Date.now(),
    annexName: "", // 附件名称（下拉选择）
    annexDate: "", // 附件日期（手动设置）
    fileName: "", // 实际文件名
    filePath: "", // 文件路径
    fileSize: 0, // 文件大小
    uploader: "当前用户",
    file: null
  };
  console.log("📝 新附件数据:", newAttachment);
  emit("add-attachment", newAttachment);
};

// 处理按钮点击事件
const handleButtonClick = index => {
  console.log("🖱️ 选择文件按钮被点击:", {
    索引: index,
    是否编辑模式: props.isEditing,
    附件数据: props.attachmentData[index]
  });
};

// 处理文件变化事件
const handleFileChange = (file, fileList, index) => {
  console.log("📁 文件选择发生变化:", {
    文件对象: file,
    文件列表: fileList,
    附件索引: index,
    文件名: file?.raw?.name || file?.name,
    文件大小: file?.raw?.size || file?.size,
    文件类型: file?.raw?.type || file?.type
  });

  // 如果有文件被选中，处理上传
  if (file && (file.raw || file.name)) {
    const actualFile = file.raw || file;
    console.log("🔄 处理实际文件:", actualFile);
    beforeUpload(actualFile, index);
  }
};

// 删除附件
const removeAttachment = async index => {
  try {
    await ElMessageBox.confirm("确定要删除此附件吗？", "确认删除", {
      type: "warning"
    });
    emit("remove-attachment", index);
    ElMessage.success("附件删除成功");
  } catch {
    // 用户取消删除
  }
};

// 更新附件信息
const updateAttachment = (index, field, value) => {
  console.log("🔄 更新附件字段:", {
    索引: index,
    字段: field,
    值: value,
    更新前数据: props.attachmentData[index]
  });

  emit("update-attachment", index, field, value);

  console.log("📊 更新后数据:", {
    更新后数据: props.attachmentData[index]
  });
};

// 文件上传前处理
const beforeUpload = (file, index) => {
  console.log("🔍 开始文件上传前处理:", {
    文件名: file.name,
    文件大小: file.size,
    文件类型: file.type,
    附件索引: index,
    当前附件数据: props.attachmentData[index]
  });

  // 检查文件大小（限制50MB）
  const maxSize = 50 * 1024 * 1024;
  if (file.size > maxSize) {
    ElMessage.error("文件大小不能超过50MB");
    return false;
  }

  // 检查文件类型
  const allowedTypes = [
    "application/pdf",
    "application/msword",
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    "application/vnd.ms-excel",
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    "image/jpeg",
    "image/jpg",
    "image/png",
    "application/zip",
    "application/x-rar-compressed"
  ];

  if (!allowedTypes.includes(file.type)) {
    ElMessage.error("不支持的文件类型，请选择PDF、Word、Excel、图片或压缩文件");
    return false;
  }

  console.log("📝 更新附件信息:", {
    索引: index,
    文件名: file.name,
    文件大小: file.size
  });

  // 更新附件信息 - 只更新实际文件相关的字段
  updateAttachment(index, "fileName", file.name);
  updateAttachment(index, "fileSize", file.size);
  updateAttachment(index, "file", file);

  console.log("✅ 附件信息更新完成:", {
    更新后的附件数据: props.attachmentData[index]
  });

  // 模拟上传成功 - 直接设置文件路径
  setTimeout(() => {
    const filePath = `/uploads/${props.contractId}/${file.name}`;
    console.log("📤 模拟上传完成，设置文件路径:", filePath);
    updateAttachment(index, "filePath", filePath);
    ElMessage.success(`文件 ${file.name} 上传成功`);
  }, 1000);

  return false; // 阻止自动上传
};

// 下载附件
const downloadAttachment = attachment => {
  if (!attachment.filePath) {
    ElMessage.warning("文件不存在或未上传");
    return;
  }

  // 创建下载链接
  const link = document.createElement("a");
  link.href = attachment.filePath;
  link.download = attachment.fileName;
  link.target = "_blank";
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
};

// 格式化文件大小
const formatFileSize = size => {
  if (!size) return "0 B";

  const units = ["B", "KB", "MB", "GB"];
  let index = 0;
  let fileSize = size;

  while (fileSize >= 1024 && index < units.length - 1) {
    fileSize /= 1024;
    index++;
  }

  return `${fileSize.toFixed(1)} ${units[index]}`;
};
</script>

<style lang="scss" scoped>

.attachments {
  padding: 8px;
}

.info-block {
  border: 1px solid #e0e0e0;
  border-radius: 4px;
  padding: 8px;
  margin-bottom: 8px;

  .block-title {
    margin: 0 0 6px 0;
    font-size: 13px;
    font-weight: 600;
    color: #333;
    border-bottom: 1px solid #f0f0f0;
    padding-bottom: 4px;
  }

  .block-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 8px;

    .header-right {
      display: flex;
      flex-direction: column;
      align-items: flex-end;
      gap: 4px;

      .file-types-info {
        .info-text {
          font-size: 12px;
          color: #666;
          background: #f8f9fa;
          padding: 2px 8px;
          border-radius: 3px;
          border: 1px solid #e9ecef;
        }
      }
    }
  }
}

.attachments-list {
  :deep(.el-table) {
    font-size: 14px;

    .el-table__header {
      th {
        background: #f8f9fa;
        font-size: 14px;
        font-weight: 500;
        color: #666;
        padding: 8px;
      }
    }

    .el-table__body {
      td {
        padding: 8px;
      }
    }
  }
}

.action-buttons {
  display: flex;
  gap: 6px;
  justify-content: center;
  align-items: center;
  flex-wrap: nowrap;
  white-space: nowrap;
}

.empty-attachments {
  text-align: center;
  color: #999;
  padding: 40px;
  font-size: 14px;
}

// 统一组件尺寸 - 符合项目规范：32px高度，14px字体
:deep(.el-input) {
  .el-input__wrapper {
    min-height: 32px !important;
    max-height: 32px !important;
  }

  .el-input__inner {
    font-size: 14px !important;
    height: 30px !important;
    line-height: 30px !important;
  }
}

:deep(.el-select) {
  .el-input__wrapper {
    min-height: 32px !important;
    max-height: 32px !important;
  }

  .el-input__inner {
    font-size: 14px !important;
    height: 30px !important;
    line-height: 30px !important;
  }
}

:deep(.el-date-editor) {
  .el-input__wrapper {
    min-height: 32px !important;
    max-height: 32px !important;
  }

  .el-input__inner {
    font-size: 14px !important;
    height: 30px !important;
    line-height: 30px !important;
  }
}

:deep(.el-button) {
  font-size: 14px !important;
  padding: 4px 8px !important;
  height: 32px !important;
}

:deep(.el-upload) {
  .el-button {
    font-size: 14px !important;
    padding: 4px 8px !important;
    height: 32px !important;
  }
}
</style>
