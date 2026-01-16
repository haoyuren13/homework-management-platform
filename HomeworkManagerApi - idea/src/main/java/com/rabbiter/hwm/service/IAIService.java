package com.rabbiter.hwm.service;

import com.rabbiter.hwm.entity.StudentFile;

import java.util.List;

public interface IAIService {
    /**
     * 调用AI接口批改单个作业
     * 
     * @param studentFile 学生作业
     * @param prompt      批改提示词
     * @return 批改后的作业，包含分数和评语
     */
    StudentFile gradeHomework(StudentFile studentFile, String prompt);

    /**
     * 批量批改作业
     * 
     * @param studentFiles 学生作业列表
     * @param prompt       批改提示词
     * @return 批改后的作业列表
     */
    List<StudentFile> batchGradeHomework(List<StudentFile> studentFiles, String prompt);

    /**
     * AI成绩分析
     * 
     * @param studentFiles 学生作业列表
     * @param prompt       分析提示词
     * @param analysisType 分析类型
     * @return 成绩分析结果
     */
    String analyzeGrades(List<StudentFile> studentFiles, String prompt, String analysisType);
}