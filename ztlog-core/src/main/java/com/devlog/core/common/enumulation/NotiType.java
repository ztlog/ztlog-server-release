package com.devlog.core.common.enumulation;

public enum NotiType {

    SIGNUP("SIGNUP", "가입 신청"),
    COMMENT("COMMENT", "새 댓글"),
    BATCH("BATCH", "통계 배치 실패");

    private final String value;
    private final String desc;

    NotiType(String v, String d) {
        value = v;
        desc = d;
    }

    public String value() {
        return value;
    }
}
