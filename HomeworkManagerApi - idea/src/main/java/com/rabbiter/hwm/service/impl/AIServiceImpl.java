package com.rabbiter.hwm.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbiter.hwm.config.AIConfig;
import com.rabbiter.hwm.entity.StudentFile;
import com.rabbiter.hwm.service.IAIService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class AIServiceImpl implements IAIService {

    @Autowired
    private AIConfig aiConfig;

    @Autowired
    private RestTemplate restTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public StudentFile gradeHomework(StudentFile studentFile, String prompt) {
        // 构建AI请求
        String requestBody = buildAIRequest(studentFile, prompt);
        String response = callAIAPI(requestBody);

        // 解析AI响应，提取分数和评语
        Map<String, Object> result = parseAIResponse(response);

        // 更新作业信息
        studentFile.setScore((Integer) result.get("score"));
        studentFile.setFlag(1); // 设置为已批改状态

        return studentFile;
    }

    @Override
    public List<StudentFile> batchGradeHomework(List<StudentFile> studentFiles, String prompt) {
        List<StudentFile> gradedFiles = new ArrayList<>();
        
        for (StudentFile studentFile : studentFiles) {
            StudentFile gradedFile = gradeHomework(studentFile, prompt);
            gradedFiles.add(gradedFile);
        }
        
        return gradedFiles;
    }
    
    @Override
    public String analyzeGrades(List<StudentFile> studentFiles, String prompt, String analysisType) {
        // 构建成绩分析的提示词
        StringBuilder gradeData = new StringBuilder();
        gradeData.append("以下是学生作业成绩数据：\n\n");
        
        // 提取成绩数据
        for (StudentFile studentFile : studentFiles) {
            gradeData.append(String.format("学生姓名：%s，作业标题：%s，分数：%d，状态：%s\n",
                    studentFile.getStudent(),
                    studentFile.getTitle(),
                    studentFile.getScore(),
                    studentFile.getFlag() == 1 ? "通过" : "未通过"));
        }
        
        // 构建完整的分析提示词
        String fullPrompt = String.format("%s\n\n%s\n\n分析类型：%s\n\n请对以上成绩数据进行详细分析，包括但不限于：\n1. 整体成绩分布\n2. 优秀、良好、及格、不及格的比例\n3. 常见问题分析\n4. 改进建议\n\n请使用清晰、专业的语言进行分析，不要使用代码格式。",
                prompt, gradeData.toString(), analysisType);
        
        // 构建AI请求
        String requestBody = buildAnalysisAIRequest(fullPrompt);
        String response = callAIAPI(requestBody);
        
        // 解析AI响应，提取分析结果
        return parseAnalysisAIResponse(response);
    }
    
    private String buildAnalysisAIRequest(String prompt) {
        // 构建AI请求的提示词
        
        // 构建请求体，适配Claude API格式
        Map<String, Object> requestMap = new HashMap<>();
        requestMap.put("model", aiConfig.getModel());
        
        // Claude API不接受消息中的system角色，而是使用顶层的system参数
        requestMap.put("system", "你是一名专业的教育数据分析专家，根据提供的学生成绩数据进行全面、深入的分析，并给出有价值的建议。");
        
        // 创建messages列表，只包含user消息
        List<Map<String, Object>> messages = new ArrayList<>();
        
        // 创建user消息
        Map<String, Object> userMsg = new HashMap<>();
        userMsg.put("role", "user");
        userMsg.put("content", prompt);
        messages.add(userMsg);
        
        requestMap.put("messages", messages);
        requestMap.put("temperature", 0.7);
        requestMap.put("max_tokens", 2000);
        
        try {
            return objectMapper.writeValueAsString(requestMap);
        } catch (Exception e) {
            throw new RuntimeException("构建AI分析请求失败", e);
        }
    }
    
    private String parseAnalysisAIResponse(String response) {
        try {
            // 解析Claude API的响应格式
            Map<String, Object> responseMap = objectMapper.readValue(response, Map.class);
            
            // 获取content数组
            List<Map<String, Object>> contentList = (List<Map<String, Object>>) responseMap.get("content");
            if (contentList != null && !contentList.isEmpty()) {
                // 获取文本内容
                return (String) contentList.get(0).get("text");
            }
            return "未获取到分析结果";
        } catch (Exception e) {
            throw new RuntimeException("解析AI分析响应失败", e);
        }
    }

    private String buildAIRequest(StudentFile studentFile, String prompt) {
        // 构建AI请求的提示词
        String fullPrompt = String.format("%s\n\n作业题目：%s\n作业内容：%s\n学生作答：%s\n\n请按照以下格式返回结果：\n分数：[0-100]\n评语：[具体评语]",
                prompt, studentFile.getTitle(), studentFile.getContent(), studentFile.getAn1());

        // 构建请求体，适配Claude API格式
        Map<String, Object> requestMap = new HashMap<>();
        requestMap.put("model", aiConfig.getModel());

        // Claude API不接受消息中的system角色，而是使用顶层的system参数
        requestMap.put("system", "你是一名专业的作业批改老师，根据提供的作业题目、内容和学生作答进行评分和评语");

        // 创建messages列表，只包含user消息
        List<Map<String, Object>> messages = new ArrayList<>();

        // 创建user消息
        Map<String, Object> userMsg = new HashMap<>();
        userMsg.put("role", "user");
        userMsg.put("content", fullPrompt);
        messages.add(userMsg);

        requestMap.put("messages", messages);
        requestMap.put("temperature", 0.7);
        requestMap.put("max_tokens", 1000);

        try {
            return objectMapper.writeValueAsString(requestMap);
        } catch (Exception e) {
            throw new RuntimeException("构建AI请求失败", e);
        }
    }

    private String callAIAPI(String requestBody) {
        // 设置请求头，适配Claude API
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(aiConfig.getApiKey());
        headers.set("anthropic-version", "2023-06-01"); // Claude API需要这个头部

        // 发送请求，使用正确的API地址（Claude API的完整地址应该是/v1/messages）
        String fullApiUrl = aiConfig.getApiUrl() + (aiConfig.getApiUrl().endsWith("/") ? "" : "/") + "messages";
        HttpEntity<String> requestEntity = new HttpEntity<>(requestBody, headers);
        ResponseEntity<String> responseEntity = restTemplate.postForEntity(fullApiUrl, requestEntity, String.class);

        return responseEntity.getBody();
    }

    private Map<String, Object> parseAIResponse(String response) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 解析Claude API的响应格式
            Map<String, Object> responseMap = objectMapper.readValue(response, Map.class);

            // 获取content数组
            List<Map<String, Object>> contentList = (List<Map<String, Object>>) responseMap.get("content");
            if (contentList != null && !contentList.isEmpty()) {
                // 获取文本内容
                String text = (String) contentList.get(0).get("text");

                // 使用正则表达式提取分数和评语
                Pattern scorePattern = Pattern.compile("分数：(\\d+)");
                Matcher scoreMatcher = scorePattern.matcher(text);

                if (scoreMatcher.find()) {
                    result.put("score", Integer.parseInt(scoreMatcher.group(1)));
                } else {
                    result.put("score", 0); // 默认分数
                }

                Pattern commentPattern = Pattern.compile("评语：(.+)");
                Matcher commentMatcher = commentPattern.matcher(text);

                if (commentMatcher.find()) {
                    result.put("comment", commentMatcher.group(1));
                } else {
                    result.put("comment", "无评语");
                }
            } else {
                result.put("score", 0);
                result.put("comment", "无评语");
            }
        } catch (Exception e) {
            throw new RuntimeException("解析AI响应失败", e);
        }

        return result;
    }
}