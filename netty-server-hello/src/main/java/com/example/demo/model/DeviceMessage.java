package com.example.demo.model;

public class DeviceMessage {
    private int deviceId;
    private String jsonData;
    private long timestamp;

    public DeviceMessage(int deviceId, String jsonData) {
        this.deviceId = deviceId;
        this.jsonData = jsonData;
        this.timestamp = System.currentTimeMillis();
    }

    public int getDeviceId() {
        return deviceId;
    }

    public String getJsonData() {
        return jsonData;
    }

    public long getTimestamp() {
        return timestamp;
    }

    @Override
    public String toString() {
        return "DeviceMessage{" +
                "deviceId=" + deviceId +
                ", jsonData='" + jsonData + '\'' +
                ", timestamp=" + timestamp +
                '}';
    }
}