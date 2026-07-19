<!DOCTYPE html>
<html>
<head><meta charset="UTF-8"><title>订单确认</title></head>
<body style="font-family: 'Microsoft YaHei',sans-serif;padding:20px;">
<div style="max-width:600px;margin:0 auto;border:1px solid #ddd;border-radius:8px;padding:30px;">
    <div style="background:#4CAF50;color:white;padding:15px;text-align:center;border-radius:4px;">
        <h2>🥬 FreshMart 订单确认</h2>
    </div>
    <p>亲爱的顾客，您的订单已确认：</p>
    <table style="width:100%;border-collapse:collapse;">
        <tr><td><strong>订单号：</strong></td><td>${orderNo}</td></tr>
        <tr><td><strong>商品：</strong></td><td>${productName}</td></tr>
        <tr><td><strong>数量：</strong></td><td>${quantity}</td></tr>
        <tr><td><strong>金额：</strong></td><td style="color:#f44336;font-size:18px;">${amount}</td></tr>
        <tr><td><strong>收货地址：</strong></td><td>${address}</td></tr>
        <tr><td><strong>下单时间：</strong></td><td>${createTime}</td></tr>
    </table>
    <hr>
    <p style="color:#666;">感谢您的购买！骑手正在路上 🛵</p>
</div>
</body>
</html>
