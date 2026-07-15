<template>
  <div class="docs-container">
    <div class="docs-sidebar">
      <h3>文档目录</h3>
      <ul class="toc">
        <li v-for="(section, i) in sections" :key="i"
            :class="{ active: activeSection === i }"
            @click="activeSection = i">
          {{ section.title }}
        </li>
      </ul>
    </div>

    <div class="docs-content">
      <!-- 快速开始 -->
      <div v-show="activeSection === 0" class="doc-section">
        <h2>快速开始</h2>
        <p>智融 MaaS 提供双协议 API 接口：OpenAI 兼容格式和 Anthropic 兼容格式，支持多种客户端接入。</p>

        <div class="info-box">
          <h4>OpenAI 格式 Base URL</h4>
          <code>http://your-domain:8089/api/v1</code>
        </div>
        <div class="info-box">
          <h4>Anthropic 格式 Base URL</h4>
          <code>http://your-domain:8089/api</code>
        </div>

        <h3>1. 获取 API Key</h3>
        <p>登录后进入 <strong>用户中心 → API Key</strong> 页面，点击"生成新密钥"获取您的 API Key。</p>
        <p>生成后可以使用"测试"按钮验证 Key 是否有效，或使用"API 调试"页面进行完整调用测试。</p>
        <div class="code-block">
          <div class="code-header">
            <span>API Key 格式</span>
          </div>
          <pre><code>sk-xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx</code></pre>
        </div>

        <h3>2. 发送请求</h3>
        <p>使用 curl 快速测试：</p>
        <div class="code-block">
          <div class="code-header">
            <span>curl</span>
            <button class="copy-btn" @click="copyCode('curl')">复制</button>
          </div>
          <pre><code>curl http://your-domain:8089/api/v1/chat/completions \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer sk-your-api-key" \
  -d '{
    "model": "deepseek",
    "messages": [
      {"role": "user", "content": "你好，请介绍一下自己"}
    ]
  }'</code></pre>
        </div>

        <h3>3. 响应示例</h3>
        <div class="code-block">
          <div class="code-header">
            <span>JSON Response</span>
          </div>
          <pre><code>{
  "id": "chatcmpl-a1b2c3d4e5f6",
  "object": "chat.completion",
  "created": 1716000000,
  "model": "deepseek",
  "choices": [
    {
      "index": 0,
      "message": {
        "role": "assistant",
        "content": "你好！我是一个AI助手，很高兴为你服务..."
      },
      "finishReason": "stop"
    }
  ],
  "usage": {
    "promptTokens": 10,
    "completionTokens": 50,
    "totalTokens": 60
  }
}</code></pre>
        </div>
      </div>

      <!-- 认证方式 -->
      <div v-show="activeSection === 1" class="doc-section">
        <h2>认证方式</h2>
        <p>所有 API 请求需要在 Header 中携带 API Key 进行认证。</p>

        <div class="code-block">
          <div class="code-header">
            <span>Authorization Header</span>
          </div>
          <pre><code>Authorization: Bearer sk-your-api-key</code></pre>
        </div>

        <div class="warn-box">
          <strong>安全提示：</strong>请勿在前端代码中暴露 API Key，应通过后端服务调用 API。
        </div>

        <h3>错误码说明</h3>
        <table class="api-table">
          <thead>
            <tr>
              <th>HTTP 状态码</th>
              <th>说明</th>
            </tr>
          </thead>
          <tbody>
            <tr>
              <td><code>200</code></td>
              <td>请求成功</td>
            </tr>
            <tr>
              <td><code>401</code></td>
              <td>认证失败，API Key 无效或缺失</td>
            </tr>
            <tr>
              <td><code>403</code></td>
              <td>权限不足，当前套餐不支持该模型</td>
            </tr>
            <tr>
              <td><code>429</code></td>
              <td>请求过于频繁，请稍后重试</td>
            </tr>
            <tr>
              <td><code>500</code></td>
              <td>服务器内部错误</td>
            </tr>
          </tbody>
        </table>
      </div>

      <!-- Chat Completions -->
      <div v-show="activeSection === 2" class="doc-section">
        <h2>Chat Completions</h2>
        <div class="endpoint-badge">POST /v1/chat/completions</div>
        <p>创建对话补全，支持普通和流式两种模式。</p>

        <h3>请求参数</h3>
        <table class="api-table">
          <thead>
            <tr>
              <th>参数</th>
              <th>类型</th>
              <th>必填</th>
              <th>说明</th>
            </tr>
          </thead>
          <tbody>
            <tr>
              <td><code>model</code></td>
              <td>string</td>
              <td>是</td>
              <td>模型类型：deepseek / openai / qwen / zhipu / mimo</td>
            </tr>
            <tr>
              <td><code>messages</code></td>
              <td>array</td>
              <td>是</td>
              <td>消息数组，包含 role 和 content</td>
            </tr>
            <tr>
              <td><code>temperature</code></td>
              <td>number</td>
              <td>否</td>
              <td>温度参数，范围 0-2，默认 0.7</td>
            </tr>
            <tr>
              <td><code>max_tokens</code></td>
              <td>integer</td>
              <td>否</td>
              <td>最大输出 Token 数</td>
            </tr>
            <tr>
              <td><code>stream</code></td>
              <td>boolean</td>
              <td>否</td>
              <td>是否流式输出，默认 false</td>
            </tr>
          </tbody>
        </table>

        <h3>messages 格式</h3>
        <div class="code-block">
          <div class="code-header">
            <span>Messages 结构</span>
          </div>
          <pre><code>[
  {"role": "system", "content": "你是一个专业的AI助手"},
  {"role": "user", "content": "请解释什么是机器学习"}
]</code></pre>
        </div>

        <h3>支持的模型</h3>
        <table class="api-table">
          <thead>
            <tr>
              <th>model 值</th>
              <th>路由到</th>
              <th>说明</th>
            </tr>
          </thead>
          <tbody>
            <tr>
              <td><code>deepseek-chat</code></td>
              <td>DeepSeek</td>
              <td>推理能力强，性价比高</td>
            </tr>
            <tr>
              <td><code>gpt-4o</code></td>
              <td>OpenAI</td>
              <td>业界领先，综合能力最强</td>
            </tr>
            <tr>
              <td><code>qwen-plus</code></td>
              <td>通义千问</td>
              <td>中文理解出色</td>
            </tr>
            <tr>
              <td><code>glm-4</code></td>
              <td>智谱 GLM-4</td>
              <td>国产自主可控</td>
            </tr>
            <tr>
              <td><code>mimo-v2.5-pro</code></td>
              <td>MiMo v2.5 Pro</td>
              <td>轻量高效</td>
            </tr>
            <tr>
              <td><code>claude-sonnet-4-6</code></td>
              <td>DeepSeek</td>
              <td>兼容 Claude Code，自动路由到 DeepSeek</td>
            </tr>
          </tbody>
        </table>
        <p>也可以使用模型类型（如 <code>deepseek</code>、<code>openai</code>）自动匹配对应模型。</p>
        <h4>模型名称自动解析规则</h4>
        <p>传入的 model 名称会按以下规则自动匹配：</p>
        <ul class="feature-list">
          <li><strong>精确匹配</strong> — 优先匹配 model_version（如 deepseek-chat、gpt-4o）</li>
          <li><strong>关键词匹配</strong> — deepseek → DeepSeek、gpt/openai → OpenAI、qwen/tongyi → 通义千问、glm/zhipu → 智谱、claude → DeepSeek</li>
          <li><strong>默认路由</strong> — 无法识别的模型名默认路由到 DeepSeek</li>
        </ul>
        <p>例如 claude-sonnet-4-6、deepseek、DeepSeek-R1 都会路由到 DeepSeek 模型。</p>
      </div>

      <!-- 流式输出 -->
      <div v-show="activeSection === 3" class="doc-section">
        <h2>流式输出</h2>
        <p>设置 <code>stream: true</code> 启用 SSE (Server-Sent Events) 流式输出。</p>

        <div class="code-block">
          <div class="code-header">
            <span>流式请求示例</span>
            <button class="copy-btn" @click="copyCode('stream')">复制</button>
          </div>
          <pre><code>curl http://your-domain:8089/api/v1/chat/completions \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer sk-your-api-key" \
  -d '{
    "model": "deepseek",
    "stream": true,
    "messages": [
      {"role": "user", "content": "写一首关于春天的诗"}
    ]
  }'</code></pre>
        </div>

        <h3>流式响应格式</h3>
        <div class="code-block">
          <div class="code-header">
            <span>SSE Events</span>
          </div>
          <pre><code>data: {"id":"chatcmpl-stream","object":"chat.completion.chunk","choices":[{"delta":{"content":"春"},"index":0,"finish_reason":null}]}

data: {"id":"chatcmpl-stream","object":"chat.completion.chunk","choices":[{"delta":{"content":"风"},"index":0,"finish_reason":null}]}

data: {"id":"chatcmpl-stream","object":"chat.completion.chunk","choices":[{"delta":{},"index":0,"finish_reason":"stop"}]}

data: [DONE]</code></pre>
        </div>
      </div>

      <!-- SDK 集成 -->
      <div v-show="activeSection === 4" class="doc-section">
        <h2>SDK 集成</h2>
        <p>由于接口兼容 OpenAI 格式，您可以直接使用 OpenAI 官方 SDK。</p>

        <h3>Python (openai)</h3>
        <div class="code-block">
          <div class="code-header">
            <span>Python</span>
            <button class="copy-btn" @click="copyCode('python')">复制</button>
          </div>
          <pre><code>from openai import OpenAI

client = OpenAI(
    api_key="sk-your-api-key",
    base_url="http://your-domain:8089/api/v1"
)

response = client.chat.completions.create(
    model="deepseek",
    messages=[
        {"role": "user", "content": "你好"}
    ]
)

print(response.choices[0].message.content)</code></pre>
        </div>

        <h3>Node.js (openai)</h3>
        <div class="code-block">
          <div class="code-header">
            <span>Node.js</span>
            <button class="copy-btn" @click="copyCode('node')">复制</button>
          </div>
          <pre><code>import OpenAI from 'openai';

const client = new OpenAI({
  apiKey: 'sk-your-api-key',
  baseURL: 'http://your-domain:8089/api/v1'
});

const response = await client.chat.completions.create({
  model: 'deepseek',
  messages: [
    { role: 'user', content: '你好' }
  ]
});

console.log(response.choices[0].message.content);</code></pre>
        </div>

        <h3>Java (okhttp)</h3>
        <div class="code-block">
          <div class="code-header">
            <span>Java</span>
            <button class="copy-btn" @click="copyCode('java')">复制</button>
          </div>
          <pre><code>OkHttpClient client = new OkHttpClient();

String json = "{"
    + "\"model\":\"deepseek\","
    + "\"messages\":[{\"role\":\"user\",\"content\":\"你好\"}]"
    + "}";

Request request = new Request.Builder()
    .url("http://your-domain:8089/api/v1/chat/completions")
    .addHeader("Authorization", "Bearer sk-your-api-key")
    .addHeader("Content-Type", "application/json")
    .post(RequestBody.create(json, MediaType.parse("application/json")))
    .build();

Response response = client.newCall(request).execute();
System.out.println(response.body().string());</code></pre>
        </div>
      </div>

      <!-- Claude Code 配置 -->
      <div v-show="activeSection === 5" class="doc-section">
        <h2>Claude Code 配置</h2>
        <p>智融 MaaS 兼容 Anthropic Messages API 格式，可直接配置到 Claude Code 中使用。</p>

        <h3>配置方式</h3>
        <p>编辑 <code>~/.claude/settings.json</code> 文件，添加以下配置：</p>
        <div class="code-block">
          <div class="code-header">
            <span>Claude Code settings.json</span>
            <button class="copy-btn" @click="copyCode('claude')">复制</button>
          </div>
          <pre><code>{
  "env": {
    "ANTHROPIC_AUTH_TOKEN": "sk-your-api-key",
    "ANTHROPIC_BASE_URL": "http://localhost:8089/api",
    "ANTHROPIC_MODEL": "claude-sonnet-4-6",
    "ANTHROPIC_DEFAULT_HAIKU_MODEL": "claude-sonnet-4-6",
    "ANTHROPIC_DEFAULT_SONNET_MODEL": "claude-sonnet-4-6",
    "ANTHROPIC_DEFAULT_OPUS_MODEL": "claude-sonnet-4-6"
  }
}</code></pre>
        </div>

        <h3>使用步骤</h3>
        <ul class="feature-list">
          <li>在用户中心生成 API Key</li>
          <li>在 settings.json 中填入 API Key、Base URL 和模型名</li>
          <li>保存文件后重新运行 <code>claude</code> 即可</li>
        </ul>

        <div class="info-box">
          <strong>提示：</strong>模型名可以使用 claude-sonnet-4-6，后端会自动路由到 DeepSeek 模型。
        </div>
      </div>
        <div class="code-block">
          <div class="code-header">
            <span>测试命令</span>
            <button class="copy-btn" @click="copyCode('test')">复制</button>
          </div>
          <pre><code># 测试模型列表
curl http://your-domain:8089/api/v1/models \
  -H "Authorization: Bearer sk-your-api-key"

# 测试对话调用
curl http://your-domain:8089/api/v1/chat/completions \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer sk-your-api-key" \
  -d '{"model":"deepseek-chat","messages":[{"role":"user","content":"Hello"}]}'</code></pre>
        </div>
      </div>

      <!-- 计费说明 -->
      <div v-show="activeSection === 6" class="doc-section">
        <h2>计费说明</h2>
        <p>智融 MaaS 采用按量计费模式，根据实际消耗的 Token 数量收费。</p>

        <h3>计费规则</h3>
        <ul class="feature-list">
          <li>按 Token 计费，输入和输出分别计价</li>
          <li>费用 = (输入Token数 / 1000 × 输入单价) + (输出Token数 / 1000 × 输出单价)</li>
          <li>支持套餐包月和按量充值两种模式</li>
          <li>每次调用后自动扣费，余额不足时拒绝请求</li>
        </ul>

        <h3>模型定价</h3>
        <table class="api-table">
          <thead>
            <tr>
              <th>路由到</th>
              <th>输入价格</th>
              <th>输出价格</th>
            </tr>
          </thead>
          <tbody>
            <tr>
              <td>DeepSeek</td>
              <td>¥0.001 / 1K tokens</td>
              <td>¥0.002 / 1K tokens</td>
            </tr>
            <tr>
              <td>OpenAI</td>
              <td>¥0.02 / 1K tokens</td>
              <td>¥0.06 / 1K tokens</td>
            </tr>
            <tr>
              <td>通义千问</td>
              <td>¥0.002 / 1K tokens</td>
              <td>¥0.006 / 1K tokens</td>
            </tr>
            <tr>
              <td>智谱 GLM</td>
              <td>¥0.005 / 1K tokens</td>
              <td>¥0.005 / 1K tokens</td>
            </tr>
            <tr>
              <td>MiMo v2.5 Pro</td>
              <td>¥0.002 / 1K tokens</td>
              <td>¥0.006 / 1K tokens</td>
            </tr>
          </tbody>
        </table>

        <div class="info-box">
          <strong>提示：</strong>具体价格以模型广场页面显示为准，管理员可在后台调整定价。
        </div>

        <h3>套餐与模型权限</h3>
        <p>不同套餐支持的模型不同，请根据需求选择合适的套餐：</p>
        <table class="api-table">
          <thead>
            <tr>
              <th>套餐</th>
              <th>可访问模型</th>
              <th>Token 配额</th>
              <th>价格</th>
            </tr>
          </thead>
          <tbody>
            <tr>
              <td><strong>基础版</strong></td>
              <td>DeepSeek</td>
              <td>10 万</td>
              <td>免费</td>
            </tr>
            <tr>
              <td><strong>专业版</strong></td>
              <td>DeepSeek、MiMo</td>
              <td>500 万</td>
              <td>¥99/月</td>
            </tr>
            <tr>
              <td><strong>企业版</strong></td>
              <td>全部模型</td>
              <td>5000 万</td>
              <td>¥999/月</td>
            </tr>
          </tbody>
        </table>

        <div class="warn-box">
          <strong>注意：</strong>使用不属于当前套餐的模型会返回 403 错误。请在用户中心 → 套餐中心升级套餐后再使用。
        </div>
      </div>
    </div>
  </div>
</template>

<script>
export default {
  name: 'DeveloperDocs',
  data() {
    return {
      activeSection: 0,
      sections: [
        { title: '快速开始' },
        { title: '认证方式' },
        { title: 'Chat Completions' },
        { title: '流式输出' },
        { title: 'SDK 集成' },
        { title: 'Claude Code 配置' },
        { title: '计费说明' }
      ]
    }
  },
  methods: {
    copyCode(type) {
      const codes = {
        curl: 'curl http://your-domain:8089/api/v1/chat/completions \\\n  -H "Content-Type: application/json" \\\n  -H "Authorization: Bearer sk-your-api-key" \\\n  -d \'{"model":"deepseek-chat","messages":[{"role":"user","content":"你好"}]}\'',
        stream: 'curl http://your-domain:8089/api/v1/chat/completions \\\n  -H "Content-Type: application/json" \\\n  -H "Authorization: Bearer sk-your-api-key" \\\n  -d \'{"model":"deepseek-chat","stream":true,"messages":[{"role":"user","content":"写一首诗"}]}\'',
        python: 'from openai import OpenAI\n\nclient = OpenAI(\n    api_key="sk-your-api-key",\n    base_url="http://your-domain:8089/api/v1"\n)\n\nresponse = client.chat.completions.create(\n    model="deepseek-chat",\n    messages=[{"role": "user", "content": "你好"}]\n)\nprint(response.choices[0].message.content)',
        node: 'import OpenAI from \'openai\';\n\nconst client = new OpenAI({\n  apiKey: \'sk-your-api-key\',\n  baseURL: \'http://your-domain:8089/api/v1\'\n});\n\nconst response = await client.chat.completions.create({\n  model: \'deepseek-chat\',\n  messages: [{ role: \'user\', content: \'你好\' }]\n});\nconsole.log(response.choices[0].message.content);',
        java: 'OkHttpClient client = new OkHttpClient();\nString json = "{\"model\":\"deepseek-chat\",\"messages\":[{\"role\":\"user\",\"content\":\"你好\"}]}";\nRequest request = new Request.Builder()\n    .url("http://your-domain:8089/api/v1/chat/completions")\n    .addHeader("Authorization", "Bearer sk-your-api-key")\n    .post(RequestBody.create(json, MediaType.parse("application/json")))\n    .build();\nResponse response = client.newCall(request).execute();',
        claude: '{\n  "env": {\n    "ANTHROPIC_AUTH_TOKEN": "sk-your-api-key",\n    "ANTHROPIC_BASE_URL": "http://localhost:8089/api",\n    "ANTHROPIC_MODEL": "claude-sonnet-4-6",\n    "ANTHROPIC_DEFAULT_HAIKU_MODEL": "claude-sonnet-4-6",\n    "ANTHROPIC_DEFAULT_SONNET_MODEL": "claude-sonnet-4-6",\n    "ANTHROPIC_DEFAULT_OPUS_MODEL": "claude-sonnet-4-6"\n  }\n}',
        test: '# 测试模型列表\ncurl http://your-domain:8089/api/v1/models \\\n  -H "Authorization: Bearer sk-your-api-key"\n\n# 测试对话调用\ncurl http://your-domain:8089/api/v1/chat/completions \\\n  -H "Content-Type: application/json" \\\n  -H "Authorization: Bearer sk-your-api-key" \\\n  -d \'{"model":"deepseek-chat","messages":[{"role":"user","content":"Hello"}]}\''
      }
      if (codes[type]) {
        navigator.clipboard.writeText(codes[type])
        this.$message.success('已复制到剪贴板')
      }
    }
  }
}
</script>

<style scoped>
.docs-container {
  display: flex;
  min-height: 100%;
  background: #f0f2f5;
}

.docs-sidebar {
  width: 220px;
  background: #fff;
  padding: 24px 16px;
  border-right: 1px solid #e2e8f0;
  flex-shrink: 0;
  position: sticky;
  top: 0;
  height: 100vh;
  overflow-y: auto;
}

.docs-sidebar h3 {
  margin: 0 0 16px;
  font-size: 14px;
  color: #94a3b8;
  text-transform: uppercase;
  letter-spacing: 1px;
}

.toc {
  list-style: none;
  padding: 0;
  margin: 0;
}

.toc li {
  padding: 10px 14px;
  border-radius: 8px;
  cursor: pointer;
  font-size: 14px;
  color: #475569;
  transition: all 0.2s;
  margin-bottom: 4px;
}

.toc li:hover {
  background: #f8fafc;
  color: #1e293b;
}

.toc li.active {
  background: rgba(99, 102, 241, 0.1);
  color: #6366f1;
  font-weight: 600;
}

.docs-content {
  flex: 1;
  padding: 32px 40px;
  max-width: 900px;
}

.doc-section {
  background: #fff;
  border-radius: 16px;
  padding: 32px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
}

.doc-section h2 {
  margin: 0 0 16px;
  font-size: 24px;
  color: #1e293b;
  font-weight: 700;
}

.doc-section h3 {
  margin: 24px 0 12px;
  font-size: 16px;
  color: #1e293b;
  font-weight: 600;
}

.doc-section p {
  font-size: 14px;
  color: #475569;
  line-height: 1.8;
  margin: 0 0 12px;
}

.endpoint-badge {
  display: inline-block;
  padding: 6px 16px;
  background: #10b981;
  color: #fff;
  border-radius: 8px;
  font-family: 'JetBrains Mono', monospace;
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 16px;
}

.code-block {
  background: #1e293b;
  border-radius: 12px;
  overflow: hidden;
  margin: 12px 0;
}

.code-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 16px;
  background: #0f172a;
  font-size: 12px;
  color: #94a3b8;
}

.copy-btn {
  padding: 4px 12px;
  background: rgba(99, 102, 241, 0.2);
  border: none;
  border-radius: 6px;
  color: #a5b4fc;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.2s;
}

.copy-btn:hover {
  background: rgba(99, 102, 241, 0.4);
}

.code-block pre {
  margin: 0;
  padding: 16px;
  overflow-x: auto;
}

.code-block code {
  font-family: 'JetBrains Mono', 'Fira Code', monospace;
  font-size: 13px;
  color: #e2e8f0;
  line-height: 1.6;
}

.api-table {
  width: 100%;
  border-collapse: collapse;
  margin: 12px 0;
  font-size: 14px;
}

.api-table th {
  text-align: left;
  padding: 10px 14px;
  background: #f8fafc;
  color: #475569;
  font-weight: 600;
  border-bottom: 2px solid #e2e8f0;
}

.api-table td {
  padding: 10px 14px;
  border-bottom: 1px solid #f1f5f9;
  color: #475569;
}

.api-table code {
  padding: 2px 6px;
  background: #f1f5f9;
  border-radius: 4px;
  font-family: 'JetBrains Mono', monospace;
  font-size: 13px;
  color: #6366f1;
}

.info-box {
  padding: 16px 20px;
  background: #eff6ff;
  border-left: 4px solid #3b82f6;
  border-radius: 0 8px 8px 0;
  margin: 16px 0;
  font-size: 14px;
  color: #1e40af;
}

.warn-box {
  padding: 16px 20px;
  background: #fef3c7;
  border-left: 4px solid #f59e0b;
  border-radius: 0 8px 8px 0;
  margin: 16px 0;
  font-size: 14px;
  color: #92400e;
}

.feature-list {
  padding-left: 20px;
  margin: 12px 0;
}

.feature-list li {
  padding: 6px 0;
  font-size: 14px;
  color: #475569;
  line-height: 1.6;
}
</style>
