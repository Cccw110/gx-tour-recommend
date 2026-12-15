package com.gx.tour.vo;

import lombok.Data;

import java.util.List;

/** AI 导游回答 */
@Data
public class AiGuideVO {

    /** 当前景点名，未指定景点时为「广西」 */
    private String spotName;
    /** 命中的问答意图 */
    private String intent;
    /** 导游回答文本 */
    private String answer;
    /** 推荐追问 */
    private List<String> suggestions;
}
