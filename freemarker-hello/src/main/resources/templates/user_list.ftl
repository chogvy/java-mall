<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>${pageTitle}</title>
    <style>
        table { width: 100%; border-collapse: collapse; }
        th, td { padding: 10px; border: 1px solid #ccc; text-align: left; }
        th { background-color: #f2f2f2; }
        .admin-badge { color: red; }
        .vip-badge { color: goldenrod; }
    </style>
</head>
<body>
    <h2>${pageTitle}</h2>
    <p>当前共 ${userList?size} 位用户</p>

    <table>
        <tr>
            <th>序号</th>
            <th>姓名</th>
            <th>年龄</th>
            <th>角色</th>
        </tr>

        <#-- 循环遍历列表 -->
        <#list userList as user>
        <tr>
            <td>${user?index + 1}</td>  <#-- ?index 获取循环索引，从0开始 -->
            <td>${user.name}</td>
            <td>${user.age}</td>
            <td>
                <#-- switch分支判断 -->
                <#switch user.role>
                    <#case "admin">
                        <span class="admin-badge">管理员</span>
                        <#break>
                    <#case "vip">
                        <span class="vip-badge">VIP会员</span>
                        <#break>
                    <#default>
                        普通用户
                </#switch>
            </td>
        </tr>
        <#else>
        <tr><td colspan="4">暂无数据</td></tr>
        </#list>
    </table>

    <#-- 自定义宏：用于复用页脚信息 -->
    <#macro footer date>
    <hr />
    <footer>
        页面生成时间：${date} | Powered by Spring Boot 3 & FreeMarker
    </footer>
    </#macro>

    <#-- 调用宏 -->
    <@footer date=.now?string("yyyy-MM-dd HH:mm:ss") />
</body>
</html>