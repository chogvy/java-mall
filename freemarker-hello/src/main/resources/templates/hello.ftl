<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <title>FreeMarker 入门示例</title>
    <style>
        .container { max-width: 600px; margin: 50px auto; padding: 20px; border: 1px solid #ddd; border-radius: 8px; }
        .pass { color: green; font-weight: bold; }
        .fail { color: red; }
        .info { background-color: #f0f0f0; padding: 10px; margin-top: 20px; }
    </style>
</head>
<body>
    <div class="container">
        <h1>欢迎, ${username}!</h1>
        <p>您的考试成绩为: ${score} 分</p>

        <#-- 使用括号包裹比较表达式 -->
        <#if (score >= 60)>
            <p class="pass">✓ 恭喜您，考试通过！</p>
        <#else>
            <p class="fail">✗ 很遗憾，考试未通过。</p>
        </#if>

        <div class="info">
            <h3>成绩分析：</h3>
            <#if (score >= 90)>
                <p>优秀！成绩等级：A</p>
            <#elseif (score >= 75)>
                <p>良好！成绩等级：B</p>
            <#elseif (score >= 60)>
                <p>及格！成绩等级：C</p>
            <#else>
                <p>不及格，需要努力！成绩等级：D</p>
            </#if>
        </div>

        <p>备注：${remark!("暂无备注信息")}</p>
        <p>是否通过：${(score >= 60)?string("是", "否")}</p>
    </div>
</body>
</html>