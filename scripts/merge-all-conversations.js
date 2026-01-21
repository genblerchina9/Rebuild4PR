const fs = require('fs');
const path = require('path');

const projectDir = 'C:/Users/46125/.claude/projects/D--Rebuild4PR';

// 读取所有JSONL文件并按时间排序
const allFiles = fs.readdirSync(projectDir)
  .filter(f => f.endsWith('.jsonl') && !f.startsWith('agent-'))
  .map(f => {
    const filePath = path.join(projectDir, f);
    const stats = fs.statSync(filePath);
    return { file: f, path: filePath, size: stats.size, mtime: stats.mtime };
  })
  .sort((a, b) => a.mtime - b.mtime);

console.log('Found', allFiles.length, 'conversation files:');
allFiles.forEach(f => {
  console.log(`  ${f.file.slice(0, 36)}... - ${new Date(f.mtime).toLocaleString('zh-CN')} - ${(f.size / 1024).toFixed(1)}KB`);
});

// 提取所有消息
let allMessages = [];

allFiles.forEach(({ file, path: filePath }) => {
  try {
    const data = fs.readFileSync(filePath, 'utf8');
    const lines = data.split('\n').filter(line => line.trim());

    lines.forEach((line) => {
      try {
        const record = JSON.parse(line);
        const timestamp = record.timestamp || '';

        // 提取用户消息
        if (record.type === 'user' && record.message) {
          let content = record.message.content || '';
          if (typeof content === 'object' && content !== null) {
            content = JSON.stringify(content, null, 2);
          }
          allMessages.push({
            type: 'user',
            content: String(content),
            timestamp,
            sourceFile: file
          });
        }

        // 提取助手消息
        if (record.type === 'assistant' && record.message) {
          let content = record.message.content || '';
          if (typeof content === 'object' && content !== null) {
            content = JSON.stringify(content, null, 2);
          }
          allMessages.push({
            type: 'assistant',
            content: String(content),
            timestamp,
            sourceFile: file
          });
        }
      } catch(e) {}
    });
  } catch(e) {
    console.error('Error processing', file, e.message);
  }
});

// 按时间排序
allMessages.sort((a, b) => {
  const t1 = new Date(a.timestamp || 0).getTime();
  const t2 = new Date(b.timestamp || 0).getTime();
  return t1 - t2;
});

console.log('\nTotal messages extracted:', allMessages.length);
console.log('Date range:',
  allMessages.length > 0 ? new Date(allMessages[0].timestamp).toLocaleDateString('zh-CN') : 'N/A',
  'to',
  allMessages.length > 0 ? new Date(allMessages[allMessages.length - 1].timestamp).toLocaleDateString('zh-CN') : 'N/A'
);

// 生成Markdown
let output = '# 购物中心运营管理系统 - 完整对话历史记录\n\n';
output += '## 统计信息\n\n';
output += '- 会话文件数量: ' + allFiles.length + '\n';
output += '- 总消息数量: ' + allMessages.length + '\n';
output += '- 用户消息: ' + allMessages.filter(m => m.type === 'user').length + '\n';
output += '- 助手消息: ' + allMessages.filter(m => m.type === 'assistant').length + '\n';
output += '- 时间跨度: ';

if (allMessages.length > 0) {
  const firstTime = new Date(allMessages[0].timestamp);
  const lastTime = new Date(allMessages[allMessages.length - 1].timestamp);
  output += firstTime.toLocaleDateString('zh-CN') + ' 至 ' + lastTime.toLocaleDateString('zh-CN') + '\n';
  output += '- 历经天数: ' + Math.ceil((lastTime - firstTime) / (1000 * 60 * 60 * 24)) + ' 天\n';
}

output += '\n---\n\n';

// 按日期分组
let currentDate = '';
allMessages.forEach((msg) => {
  const msgDate = msg.timestamp ? new Date(msg.timestamp).toLocaleDateString('zh-CN') : '';

  if (msgDate !== currentDate) {
    if (currentDate) output += '\n';
    output += '## ' + msgDate + '\n\n';
    currentDate = msgDate;
  }

  const label = msg.type === 'user' ? '👤 用户' : '🤖 助手';
  const time = msg.timestamp ? new Date(msg.timestamp).toLocaleTimeString('zh-CN') : '';

  output += '### ' + label;
  if (time) output += ' ' + time;
  output += '\n\n';

  // 限制每条消息的长度，避免文件过大
  let content = msg.content;
  if (content.length > 5000) {
    content = content.substring(0, 5000) + '\n\n...(内容过长，已截断)...';
  }
  output += content + '\n\n';
  output += '---\n\n';
});

// 写入文件
const outputFile = 'D:/Rebuild4PR/docs/project-complete-conversation-history.md';
fs.writeFileSync(outputFile, output, 'utf8');

console.log('\nDone!');
console.log('Output file:', outputFile);
console.log('File size:', (output.length / 1024).toFixed(1), 'KB');
