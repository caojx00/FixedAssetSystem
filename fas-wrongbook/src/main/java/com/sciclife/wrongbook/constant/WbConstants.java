package com.sciclife.wrongbook.constant;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 错题本模块常量：学段年级、九大学科、题型、难度、状态
 *
 * @author ruoyi
 */
public final class WbConstants
{
    /** 年级：小学1-6、初中1-3、高中1-3 */
    public static final Set<String> GRADES = Collections.unmodifiableSet(new LinkedHashSet<String>(Arrays.asList(
            "小学一年级", "小学二年级", "小学三年级", "小学四年级", "小学五年级", "小学六年级",
            "初中一年级", "初中二年级", "初中三年级",
            "高中一年级", "高中二年级", "高中三年级")));

    /** 科目：语文、数学、英语、物理、化学、生物、历史、政治、地理 */
    public static final Set<String> SUBJECTS = Collections.unmodifiableSet(new LinkedHashSet<String>(Arrays.asList(
            "语文", "数学", "英语", "物理", "化学", "生物", "历史", "政治", "地理")));

    /** 小学阶段科目 */
    public static final Set<String> PRIMARY_SUBJECTS = Collections.unmodifiableSet(new LinkedHashSet<String>(Arrays.asList(
            "语文", "数学", "英语")));

    /** 初中阶段科目 */
    public static final Set<String> JUNIOR_SUBJECTS = Collections.unmodifiableSet(new LinkedHashSet<String>(Arrays.asList(
            "语文", "数学", "英语", "物理", "化学", "政治")));

    /** 高中阶段科目 */
    public static final Set<String> SENIOR_SUBJECTS = Collections.unmodifiableSet(new LinkedHashSet<String>(Arrays.asList(
            "语文", "数学", "英语", "物理", "化学", "生物", "历史", "政治", "地理")));

    /** 题型 */
    public static final Set<String> QUESTION_TYPES = Collections.unmodifiableSet(new LinkedHashSet<String>(Arrays.asList(
            "单选题", "多选题", "填空题", "判断题", "解答题", "作文题", "其他")));

    /** 难度 */
    public static final Set<String> DIFFICULTIES = Collections.unmodifiableSet(new LinkedHashSet<String>(Arrays.asList(
            "简单", "中等", "困难")));

    /** 错题状态 */
    public static final Set<String> QUESTION_STATUSES = Collections.unmodifiableSet(new LinkedHashSet<String>(Arrays.asList(
            "0", "1", "2")));

    /** 单份试卷最大题目数 */
    public static final int MAX_PAPER_QUESTIONS = 200;

    /** 单题默认分值 */
    public static final BigDecimal DEFAULT_SCORE = new BigDecimal("5");

    /** 单题最大分值 */
    public static final BigDecimal MAX_SCORE = new BigDecimal("100");

    /** 默认每题作答空白高度（毫米） */
    public static final int DEFAULT_QUESTION_GAP = 10;

    /** 每题作答空白高度上限（毫米） */
    public static final int MAX_QUESTION_GAP = 100;

    private WbConstants()
    {
    }

    /**
     * 按年级前缀获取对应学段科目集合
     *
     * @param grade 年级
     * @return 科目集合，年级未知时返回null
     */
    public static Set<String> getSubjectsByGrade(String grade)
    {
        if (grade == null)
        {
            return null;
        }
        if (grade.startsWith("小学"))
        {
            return PRIMARY_SUBJECTS;
        }
        if (grade.startsWith("初中"))
        {
            return JUNIOR_SUBJECTS;
        }
        if (grade.startsWith("高中"))
        {
            return SENIOR_SUBJECTS;
        }
        return null;
    }

    /**
     * 获取年级对应学段名称
     *
     * @param grade 年级
     * @return 学段名称
     */
    public static String getStageName(String grade)
    {
        if (grade != null)
        {
            if (grade.startsWith("小学"))
            {
                return "小学";
            }
            if (grade.startsWith("初中"))
            {
                return "初中";
            }
            if (grade.startsWith("高中"))
            {
                return "高中";
            }
        }
        return "";
    }
}
