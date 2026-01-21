const fs = require('fs');

// 读取JSONL文件
const data = fs.readFileSync('C:/Users/46125/.claude/projects/D--Rebuild4PR/70d98a34-389d-41cf-abb8-76b6f9c17aae.jsonl', 'utf8');
const lines = data.split('\n').filter(line => line.trim());

let output = '# 购物中心运营管理系统 - 完整对话记录\n\n';
output += '## 统计信息\n\n';
output += '- 总记录数: ' + lines.length + '\n';

let messages = [];

// 解析每条记录
lines.forEach((line) => {
  try {
    const record = JSON.parse(line);

    // 提取用户消息
    if (record.type === 'user' && record.message) {
      let content = record.message.content || '';
      // 如果content是对象，尝试转换为文本
      if (typeof content === 'object' && content !== null) {
        content = JSON.stringify(content, null, 2);
      }
      messages.push({
        type: 'user',
        content: String(content),
        timestamp: record.timestamp || ''
      });
    }

    // 提取助手消息
    if (record.type === 'assistant' && record.message) {
      let content = record.message.content || '';
      // 如果content是对象，尝试转换为文本
      if (typeof content === 'object' && content !== null) {
        content = JSON.stringify(content, null, 2);
      }
      messages.push({
        type: 'assistant',
        content: String(content),
        timestamp: record.timestamp || ''
      });
    }
  } catch(e) {}
});

output += '- 用户消息: ' + messages.filter(m => m.type === 'user').length + '\n';
output += '- 助手消息: ' + messages.filter(m => m.type === 'assistant').length + '\n\n';
output += '---\n\n';

// 输出对话
messages.forEach((msg) => {
  const label = msg.type === 'user' ? '👤 用户' : '🤖 助手';
  const time = msg.timestamp ? new Date(msg.timestamp).toLocaleString('zh-CN') : '';

  output += '### ' + label;
  if (time) output += ' - ' + time;
  output += '\n\n';

  output += msg.content + '\n\n';
  output += '---\n\n';
});

// 写入文件
fs.writeFileSync('D:/Rebuild4PR/docs/complete-conversation-history.md', output, 'utf8');
console.log('Done!');
console.log('Total messages:', messages.length);
console.log('File saved to: D:/Rebuild4PR/docs/complete-conversation-history.md');
