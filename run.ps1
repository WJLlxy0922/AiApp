# 后端一键启动脚本：设置环境变量后运行 Spring Boot
# 用法：在项目根目录执行  .\run.ps1
# 密钥从 .env 文件读取（该文件已被 .gitignore 忽略，不会提交到 Git）

$ErrorActionPreference = "Stop"

# JDK 17 路径（如果你的 JDK 17 装在其他位置，改这里）
$jdk17 = "E:\2_projectQingLv\jdk\jdk-17.0.20"

# --- 1. 读取 .env 中的环境变量 ---
$envFile = Join-Path $PSScriptRoot ".env"
if (Test-Path $envFile) {
    Get-Content $envFile | ForEach-Object {
        $line = $_.Trim()
        if ($line -and -not $line.StartsWith("#") -and $line -match "^(?<k>[^=]+)=(?<v>.*)$") {
            $name = $Matches['k'].Trim()
            $value = $Matches['v'].Trim()
            if (-not [Environment]::GetEnvironmentVariable($name, "Process")) {
                [Environment]::SetEnvironmentVariable($name, $value, "Process")
            }
        }
    }
}

# --- 2. 校验 DEEPSEEK_API_KEY ---
if (-not $env:DEEPSEEK_API_KEY) {
    Write-Host "错误：未设置 DEEPSEEK_API_KEY" -ForegroundColor Red
    Write-Host "请在项目根目录的 .env 文件中写入：DEEPSEEK_API_KEY=sk-你的密钥" -ForegroundColor Yellow
    exit 1
}

# --- 3. 设置 JAVA_HOME 为 JDK 17（项目要求 Java 17） ---
if (-not (Test-Path $jdk17)) {
    Write-Host "错误：找不到 JDK 17：$jdk17" -ForegroundColor Red
    Write-Host "请修改 run.ps1 开头的 `$jdk17 路径" -ForegroundColor Yellow
    exit 1
}
$env:JAVA_HOME = $jdk17

Write-Host "JAVA_HOME = $env:JAVA_HOME"
Write-Host "DEEPSEEK_API_KEY 已从 .env 读取"
Write-Host "正在启动后端（端口 8080）..."

# --- 4. 启动后端 ---
mvn spring-boot:run
