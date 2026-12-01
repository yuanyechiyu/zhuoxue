package com.zhuoxue.api.common;

import java.util.List;

public final class UserStages {

    public static final List<String> ALL = List.of("小学", "初中", "高中", "大学", "成人/职业");

    private UserStages() {
    }

    public static boolean isValid(String stage) {
        return stage != null && ALL.contains(stage);
    }
}