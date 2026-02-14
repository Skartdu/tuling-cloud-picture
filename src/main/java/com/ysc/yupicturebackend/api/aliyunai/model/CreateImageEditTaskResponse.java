package com.ysc.yupicturebackend.api.aliyunai.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateImageEditTaskResponse {

    /**
     * 请求唯一标识
     */
    private String requestId;

    /**
     * 使用量统计
     */
    private Usage usage;

    /**
     * 输出结果
     */
    private Output output;

    /**
     * 接口错误码（成功时不返回）
     */
    private String code;

    /**
     * 接口错误信息（成功时不返回）
     */
    private String message;

    @Data
    public static class Usage {
        /**
         * 输入图片数量
         */
        private Integer imageCount;

        /**
         * 输出图片宽度
         */
        private Integer width;

        /**
         * 输出图片高度
         */
        private Integer height;
    }

    @Data
    public static class Output {
        /**
         * 结果列表
         */
        private List<Choice> choices;

        @Data
        public static class Choice {
            /**
             * 结束原因
             */
            private String finishReason;

            /**
             * 响应消息
             */
            private Message message;

            @Data
            public static class Message {
                /**
                 * 角色，固定为assistant
                 */
                private String role;

                /**
                 * 内容列表（包含输出图片URL）
                 */
                private List<Map<String, String>> content;
            }
        }
    }
}