package com.freshmart.logistics.server.model;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;

public class LogisticsReport {
    private int riderId;
    private String orderId;
    private double lat;
    private double lng;
    private double temperature;
    private long timestamp;

    public LogisticsReport(int riderId, String jsonData) {
        this.riderId = riderId;
        this.timestamp = System.currentTimeMillis();
        JSONObject json = JSON.parseObject(jsonData);
        this.orderId = json.getString("orderId");
        this.lat = json.getDoubleValue("lat");
        this.lng = json.getDoubleValue("lng");
        this.temperature = json.getDoubleValue("temp");
    }

    public int getRiderId() { return riderId; }
    public String getOrderId() { return orderId; }
    public double getLat() { return lat; }
    public double getLng() { return lng; }
    public double getTemperature() { return temperature; }
    public long getTimestamp() { return timestamp; }

    @Override
    public String toString() {
        return "LogisticsReport{riderId=" + riderId + ", orderId='" + orderId + '\'' +
                ", lat=" + lat + ", lng=" + lng + ", temp=" + temperature + '}';
    }
}
