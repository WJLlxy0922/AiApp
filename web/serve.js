/**
 * 零依赖静态服务器（Node.js）。
 *
 * 为什么需要它：直接用 file:// 打开 index.html 时，页面 Origin 是 "null"，
 * 虽然后端已放行，但部分浏览器对 file:// 的 fetch 限制更严；起一个 http
 * 服务更接近真实开发环境。
 *
 * 用法：
 *   node web/serve.js            # 默认 http://127.0.0.1:5173
 *   set PORT=8081 && node web/serve.js
 */
'use strict';

var http = require('http');
var fs = require('fs');
var path = require('path');

var PORT = Number(process.env.PORT || 5173);
var ROOT = __dirname;

var MIME = {
  '.html': 'text/html; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.ico': 'image/x-icon',
  '.map': 'application/json; charset=utf-8'
};

var server = http.createServer(function (req, res) {
  var urlPath;
  try {
    urlPath = decodeURIComponent((req.url || '/').split('?')[0]);
  } catch (e) {
    res.writeHead(400, { 'Content-Type': 'text/plain; charset=utf-8' });
    return res.end('400 Bad Request');
  }

  if (urlPath === '/') urlPath = '/index.html';

  var filePath = path.join(ROOT, path.normalize(urlPath));

  // 防止 ../ 越权读取 web 目录之外的文件
  if (filePath.indexOf(ROOT) !== 0) {
    res.writeHead(403, { 'Content-Type': 'text/plain; charset=utf-8' });
    return res.end('403 Forbidden');
  }

  fs.readFile(filePath, function (err, data) {
    if (err) {
      res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' });
      return res.end('404 Not Found: ' + urlPath);
    }
    res.writeHead(200, {
      'Content-Type': MIME[path.extname(filePath).toLowerCase()] || 'application/octet-stream',
      'Cache-Control': 'no-store'
    });
    res.end(data);
  });
});

server.listen(PORT, '127.0.0.1', function () {
  console.log('AiApp 前端已启动: http://127.0.0.1:' + PORT);
  console.log('后端默认地址: http://localhost:8080 （可在页面顶部修改）');
});
