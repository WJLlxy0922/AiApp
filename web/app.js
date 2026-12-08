/* ==========================================================================
 * AiApp 对话台 —— 前端逻辑
 *
 * 对接后端三个接口：
 *   1. POST /api/chat          { message }  ->  { reply }
 *   2. GET  /api/chat?message= ...          ->  { reply }
 *   3. POST /api/chat/stream   { message }  ->  text/event-stream, 每帧 "data: <片段>"
 *
 * 无框架、无构建、无依赖：直接用原生 fetch 与 ReadableStream 解析 SSE。
 * ========================================================================== */
(function () {
  'use strict';

  var STORAGE_KEY = 'aiapp.console';
  var CONVERSATION_KEY = 'aiapp.conversationId';

  // ------------------------------------------------------------------ 状态 --
  var state = {
    baseUrl: 'http://localhost:8080',
    mode: 'stream',      // 'stream' | 'sync'
    busy: false,
    controller: null,    // AbortController
    stick: true          // 是否自动吸底
  };

  // 会话 ID：同一会话内所有消息共享一个 ID，后端据此记住多轮上下文
  var conversationId = null;

  function newConversationId() {
    if (window.crypto && crypto.randomUUID) return crypto.randomUUID();
    return 'c-' + Date.now() + '-' + Math.random().toString(36).slice(2, 10);
  }

  function loadConversationId() {
    try {
      var saved = localStorage.getItem(CONVERSATION_KEY);
      if (saved) return saved;
    } catch (e) { /* 忽略 */ }
    var id = newConversationId();
    try { localStorage.setItem(CONVERSATION_KEY, id); } catch (e) { /* 忽略 */ }
    return id;
  }

  function resetConversation() {
    conversationId = newConversationId();
    try { localStorage.setItem(CONVERSATION_KEY, conversationId); } catch (e) { /* 忽略 */ }
  }

  // ------------------------------------------------------------------ 元素 --
  var el = {
    baseUrl: document.getElementById('baseUrl'),
    modeSwitch: document.getElementById('modeSwitch'),
    pingBtn: document.getElementById('pingBtn'),
    clearBtn: document.getElementById('clearBtn'),
    chat: document.getElementById('chat'),
    empty: document.getElementById('emptyState'),
    emptyMode: document.getElementById('emptyMode'),
    chips: document.getElementById('chips'),
    input: document.getElementById('input'),
    sendBtn: document.getElementById('sendBtn'),
    stopBtn: document.getElementById('stopBtn'),
    status: document.getElementById('status'),
    statusText: document.getElementById('statusText'),
    counter: document.getElementById('counter'),
    reqInfo: document.getElementById('reqInfo')
  };

  // ------------------------------------------------------------ 小工具函数 --
  function escapeHtml(s) {
    return String(s).replace(/[&<>"']/g, function (c) {
      return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
    });
  }

  /**
   * 极简 Markdown 渲染：只支持代码块 / 行内代码 / 加粗。
   * 先做 HTML 转义再替换，保证模型输出不会注入标签。
   */
  function renderRich(node, text) {
    var html = escapeHtml(text);
    html = html.replace(/```[^\n]*\n([\s\S]*?)```/g, function (_, code) {
      return '<pre><code>' + code.replace(/\n$/, '') + '</code></pre>';
    });
    html = html.replace(/`([^`\n]+)`/g, '<code>$1</code>');
    html = html.replace(/\*\*([^*\n]+)\*\*/g, '<strong>$1</strong>');
    node.innerHTML = html;
  }

  function fmtMs(ms) {
    return ms < 1000 ? Math.round(ms) + ' ms' : (ms / 1000).toFixed(2) + ' s';
  }

  function setStatus(kind, text) {
    el.status.setAttribute('data-state', kind);
    el.statusText.textContent = text;
  }

  function saveSettings() {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify({
        baseUrl: state.baseUrl,
        mode: state.mode
      }));
    } catch (e) { /* 隐私模式下忽略 */ }
  }

  function loadSettings() {
    try {
      var raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return;
      var saved = JSON.parse(raw);
      if (saved.baseUrl) state.baseUrl = saved.baseUrl;
      if (saved.mode === 'sync' || saved.mode === 'stream') state.mode = saved.mode;
    } catch (e) { /* 忽略损坏的数据 */ }
  }

  function normalizeBase(url) {
    return String(url || '').trim().replace(/\/+$/, '');
  }

  // ---------------------------------------------------------------- 滚动 --
  function nearBottom() {
    var c = el.chat;
    return c.scrollHeight - c.scrollTop - c.clientHeight < 80;
  }

  function scrollToBottom(force) {
    if (!force && !state.stick) return;
    el.chat.scrollTop = el.chat.scrollHeight;
  }

  el.chat.addEventListener('scroll', function () {
    state.stick = nearBottom();
  });

  // ---------------------------------------------------------------- 渲染 --
  function hideEmpty() {
    if (el.empty && el.empty.parentNode) el.empty.parentNode.removeChild(el.empty);
    el.empty = null;
  }

  function addMessage(role, text) {
    hideEmpty();
    state.stick = nearBottom();

    var wrap = document.createElement('div');
    wrap.className = 'msg ' + role;

    var avatar = document.createElement('div');
    avatar.className = 'avatar';
    avatar.textContent = role === 'user' ? '我' : 'AI';

    var bubble = document.createElement('div');
    bubble.className = 'bubble';

    var content = document.createElement('div');
    content.className = 'content';
    content.textContent = text || '';

    var meta = document.createElement('div');
    meta.className = 'meta';

    bubble.appendChild(content);
    bubble.appendChild(meta);
    wrap.appendChild(avatar);
    wrap.appendChild(bubble);
    el.chat.appendChild(wrap);
    scrollToBottom();

    return { root: wrap, bubble: bubble, content: content, meta: meta };
  }

  function addError(text, detail) {
    var m = addMessage('ai', '');
    m.bubble.classList.add('error');
    m.bubble.querySelector('.content').textContent = text;
    if (detail) {
      var pre = document.createElement('pre');
      pre.style.cssText = 'margin:8px 0 0;font-size:12px;white-space:pre-wrap';
      pre.textContent = detail;
      m.bubble.appendChild(pre);
    }
    var badge = document.createElement('span');
    badge.className = 'badge err';
    badge.textContent = '请求失败';
    m.meta.appendChild(badge);
    scrollToBottom(true);
    return m;
  }

  function metaBadge(container, cls, text) {
    var b = document.createElement('span');
    b.className = 'badge ' + cls;
    b.textContent = text;
    container.appendChild(b);
    return b;
  }

  // ------------------------------------------------------------ 连通性检测 --
  function ping() {
    var base = normalizeBase(el.baseUrl.value) || state.baseUrl;
    el.pingBtn.disabled = true;
    setStatus('busy', '检测中…');

    var started = Date.now();
    // 故意不带 message：后端会返回 400。只要能拿到 HTTP 响应（哪怕是 400）
    // 就说明网络与 CORS 都通了，而且不会消耗模型 token。
    fetch(base + '/api/chat', { method: 'GET' })
      .then(function (res) {
        var degraded = res.status === 400;
        setStatus('online', degraded
          ? '已连接（' + (Date.now() - started) + ' ms）'
          : '已连接 HTTP ' + res.status);
        return res;
      })
      .catch(function (err) {
        setStatus('bad', '连接失败');
        addError('无法连接后端：' + base, String(err && err.message ? err.message : err) +
          '\n\n排查清单：\n1) 后端是否已启动（mvn spring-boot:run 或 java -jar target/*.jar）\n2) 地址端口是否正确（默认 http://localhost:8080）\n3) 后端是否包含 WebCorsConfig（跨源被拦时浏览器控制台会报 CORS 错误）');
      })
      .finally(function () {
        el.pingBtn.disabled = false;
      });
  }

  // -------------------------------------------------------------- 同步调用 --
  function sendSync(base, text) {
    var started = Date.now();
    var target = addMessage('ai', '');
    var badge = metaBadge(target.meta, 'sync', '同步');
    var typing = document.createElement('span');
    typing.className = 'typing';
    typing.innerHTML = '<i></i><i></i><i></i>';
    target.content.appendChild(typing);

    state.controller = new AbortController();

    return fetch(base + '/api/chat', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ message: text, conversationId: conversationId }),
      signal: state.controller.signal
    })
      .then(function (res) {
        return res.text().then(function (body) {
          return { res: res, body: body };
        });
      })
      .then(function (r) {
        typing.remove();
        var data = safeJson(r.body);
        if (!r.res.ok) {
          target.bubble.classList.add('error');
          target.content.textContent = (data && data.error) ? data.error : ('HTTP ' + r.res.status);
          badge.textContent = 'HTTP ' + r.res.status;
          badge.className = 'badge err';
          scrollToBottom(true);
          return;
        }
        var reply = (data && data.reply) || '';
        renderRich(target.content, reply);
        badge.textContent = '同步 · ' + fmtMs(Date.now() - started) + ' · ' + reply.length + ' 字';
        scrollToBottom();
      })
      .catch(function (err) {
        typing.remove();
        if (err && err.name === 'AbortError') {
          badge.textContent = '已停止';
          target.content.textContent = target.content.textContent || '（已停止）';
          return;
        }
        target.bubble.classList.add('error');
        target.content.textContent = '请求异常：' + (err && err.message ? err.message : err);
        target.bubble.appendChild(hintPara('若浏览器控制台提示 CORS，说明后端缺少 WebCorsConfig 或来源未被放行。'));
        scrollToBottom(true);
      })
      .finally(function () {
        state.controller = null;
      });
  }

  function hintPara(text) {
    var p = document.createElement('div');
    p.style.cssText = 'margin-top:8px;font-size:12px;opacity:.8';
    p.textContent = text;
    return p;
  }

  function safeJson(text) {
    try { return JSON.parse(text); } catch (e) { return null; }
  }

  // -------------------------------------------------------------- 流式调用 --
  function sendStream(base, text) {
    var started = Date.now();
    var target = addMessage('ai', '');
    var badge = metaBadge(target.meta, 'stream', '流式');
    var caret = document.createElement('span');
    caret.className = 'caret';
    target.content.appendChild(caret);
    var acc = '';

    // 计时器：流式过程中实时显示已耗时
    var ticker = setInterval(function () {
      badge.textContent = '流式 · ' + fmtMs(Date.now() - started) + ' · ' + acc.length + ' 字';
    }, 100);

    state.controller = new AbortController();

    return fetch(base + '/api/chat/stream', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Accept': 'text/event-stream'
      },
      body: JSON.stringify({ message: text, conversationId: conversationId }),
      signal: state.controller.signal
    })
      .then(function (res) {
        if (!res.ok) {
          return res.text().then(function (body) {
            var data = safeJson(body);
            throw new Error((data && data.error) || body || ('HTTP ' + res.status));
          });
        }
        if (!res.body) {
          throw new Error('当前浏览器不支持流式读取（response.body 为空）');
        }
        return readSse(res.body, function (delta) {
          acc += delta;
          target.content.textContent = acc;
          target.content.appendChild(caret);
          scrollToBottom();
        });
      })
      .then(function () {
        clearInterval(ticker);
        caret.remove();
        if (!acc) {
          target.content.textContent = '（模型没有返回内容）';
        } else {
          renderRich(target.content, acc);
        }
        badge.textContent = '流式 · ' + fmtMs(Date.now() - started) + ' · ' + acc.length + ' 字';
        scrollToBottom();
      })
      .catch(function (err) {
        clearInterval(ticker);
        caret.remove();
        if (err && err.name === 'AbortError') {
          if (acc) renderRich(target.content, acc);
          badge.textContent = '已停止 · ' + fmtMs(Date.now() - started);
          badge.className = 'badge err';
          return;
        }
        target.bubble.classList.add('error');
        target.content.textContent = '流式请求失败：' + (err && err.message ? err.message : err);
        target.bubble.appendChild(hintPara('确认后端已启动，且 /api/chat/stream 返回 text/event-stream。'));
        badge.textContent = '失败';
        badge.className = 'badge err';
        scrollToBottom(true);
      })
      .finally(function () {
        state.controller = null;
      });
  }

  /**
   * 逐帧解析 SSE 响应体。
   *
   * 帧格式（Spring MVC 输出）：
   *   data: Hello\n\n
   *   data:  there\n\n
   * 一个事件内可能有多行 data，按规范用 "\n" 拼接。
   *
   * @param {ReadableStream} body  fetch 的原始字节流
   * @param {(delta:string)=>void} onDelta 每收到一段文本回调一次
   * @returns {Promise<void>}
   */
  function readSse(body, onDelta) {
    var reader = body.getReader();
    var decoder = new TextDecoder('utf-8');
    var buffer = '';

    function handleEvent(rawEvent) {
      var dataLines = [];
      rawEvent.split('\n').forEach(function (line) {
        if (line.indexOf('data:') === 0) {
          var value = line.slice(5);
          if (value.charAt(0) === ' ') value = value.slice(1);
          dataLines.push(value);
        }
      });
      if (dataLines.length) onDelta(dataLines.join('\n'));
    }

    function pump() {
      return reader.read().then(function (chunk) {
        if (chunk.done) {
          // 收尾：处理缓冲区里可能残留的最后一帧
          var tail = buffer.replace(/\r\n/g, '\n').trim();
          if (tail) handleEvent(tail);
          return;
        }
        buffer += decoder.decode(chunk.value, { stream: true });
        buffer = buffer.replace(/\r\n/g, '\n');

        var idx;
        while ((idx = buffer.indexOf('\n\n')) !== -1) {
          var rawEvent = buffer.slice(0, idx);
          buffer = buffer.slice(idx + 2);
          if (rawEvent.trim()) handleEvent(rawEvent);
        }
        return pump();
      });
    }

    return pump();
  }

  // -------------------------------------------------------------- 发送入口 --
  function send() {
    if (state.busy) return;
    var text = el.input.value.trim();
    if (!text) {
      el.input.focus();
      return;
    }

    var base = normalizeBase(el.baseUrl.value) || state.baseUrl;
    addMessage('user', text);
    el.input.value = '';
    autosize();
    updateCounter();
    setBusy(true);
    setStatus('busy', '生成中…');

    var job = state.mode === 'sync' ? sendSync(base, text) : sendStream(base, text);

    job.then(function () {
      setBusy(false);
      setStatus('online', '就绪');
      el.input.focus();
    });
  }

  function setBusy(busy) {
    state.busy = busy;
    el.sendBtn.disabled = busy;
    el.stopBtn.classList.toggle('hidden', !busy || state.mode !== 'stream');
    el.input.disabled = false;
  }

  // ---------------------------------------------------------------- 输入区 --
  function autosize() {
    el.input.style.height = 'auto';
    el.input.style.height = Math.min(el.input.scrollHeight, 160) + 'px';
  }

  function updateCounter() {
    el.counter.textContent = el.input.value.length + ' 字';
  }

  function setMode(mode) {
    state.mode = mode;
    Array.prototype.forEach.call(el.modeSwitch.children, function (btn) {
      btn.classList.toggle('active', btn.getAttribute('data-mode') === mode);
    });
    el.reqInfo.textContent = mode === 'sync' ? 'POST /api/chat' : 'POST /api/chat/stream';
    if (el.emptyMode) el.emptyMode.textContent = mode === 'sync' ? '同步' : '流式';
    el.stopBtn.classList.toggle('hidden', !state.busy || mode !== 'stream');
    saveSettings();
  }

  // ---------------------------------------------------------------- 事件 --
  el.modeSwitch.addEventListener('click', function (e) {
    var btn = e.target.closest ? e.target.closest('button[data-mode]') : null;
    if (btn) setMode(btn.getAttribute('data-mode'));
  });

  el.baseUrl.addEventListener('change', function () {
    state.baseUrl = normalizeBase(el.baseUrl.value);
    el.baseUrl.value = state.baseUrl;
    saveSettings();
    setStatus('idle', '未检测');
  });

  el.pingBtn.addEventListener('click', ping);

  el.clearBtn.addEventListener('click', function () {
    if (state.busy && state.controller) state.controller.abort();
    el.chat.innerHTML = '';
    state.stick = true;
    resetConversation();
    setStatus('idle', '未检测');
  });

  el.sendBtn.addEventListener('click', send);

  el.stopBtn.addEventListener('click', function () {
    if (state.controller) state.controller.abort();
  });

  el.input.addEventListener('input', function () {
    autosize();
    updateCounter();
  });

  el.input.addEventListener('keydown', function (e) {
    // e.isComposing：中文输入法选词时的 Enter 不应触发发送
    if (e.key === 'Enter' && !e.shiftKey && !e.isComposing) {
      e.preventDefault();
      send();
    }
  });

  el.chips.addEventListener('click', function (e) {
    var chip = e.target.closest ? e.target.closest('.chip') : null;
    if (!chip) return;
    el.input.value = chip.textContent;
    autosize();
    updateCounter();
    el.input.focus();
  });

  // ---------------------------------------------------------------- 启动 --
  loadSettings();
  conversationId = loadConversationId();
  state.baseUrl = normalizeBase(state.baseUrl) || 'http://localhost:8080';
  el.baseUrl.value = state.baseUrl;
  setMode(state.mode);
  autosize();
  updateCounter();
  el.input.focus();
  ping();
})();
