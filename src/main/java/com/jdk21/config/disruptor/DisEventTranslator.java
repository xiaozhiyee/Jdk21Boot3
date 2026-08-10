package com.jdk21.config.disruptor;

import com.lmax.disruptor.EventTranslatorVararg;
import com.lmax.disruptor.RingBuffer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 事件转换器(简化生产者发送信息时操作)
 * user: pzy
 * date: 2025/4/29 11:51
 */
@Component
@RequiredArgsConstructor
public class DisEventTranslator {

    private final RingBuffer<MessageModel> ringBuffer;

    private static final EventTranslatorVararg<MessageModel> TRANSLATOR = (event, sequence, args) -> {
        // 注意：需要自行保证参数顺序和类型的正确性
        if (args != null && args.length > 0) {
            event.setMessage((String) args[0]);       // 第一个参数：消息内容
            if (args.length > 1) {
                event.setBeanName((String) args[1]);  // 第二个参数：bean名称
            }
        }
    };

    /**
     * 信息发送
     * @param data 数据
     * @param beanName bean名称
     */
    public void onData(String data,String beanName){
        ringBuffer.publishEvent(TRANSLATOR,data,beanName);
    }

}
