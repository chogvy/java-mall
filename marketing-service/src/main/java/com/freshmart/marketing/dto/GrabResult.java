package com.freshmart.marketing.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GrabResult {

    private boolean success;
    private Long couponId;
    private Long remaining;
    private String message;

    public static GrabResult success(Long id, Long remaining) {
        return new GrabResult(true, id, remaining, "领取成功");
    }

    public static GrabResult fail(String msg) {
        return new GrabResult(false, null, null, msg);
    }
}
