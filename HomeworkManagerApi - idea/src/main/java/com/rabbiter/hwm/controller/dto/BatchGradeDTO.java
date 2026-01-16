package com.rabbiter.hwm.controller.dto;

import java.util.List;

public class BatchGradeDTO {
    private List<Integer> ids;
    private String prompt;

    public List<Integer> getIds() {
        return ids;
    }

    public void setIds(List<Integer> ids) {
        this.ids = ids;
    }

    public String getPrompt() {
        return prompt;
    }

    public void setPrompt(String prompt) {
        this.prompt = prompt;
    }
}