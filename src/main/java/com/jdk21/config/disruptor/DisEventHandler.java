package com.jdk21.config.disruptor;


import com.jdk21.comment.beanUtils.SpringBeanUtils;
import com.jdk21.comment.contract.DisHandler;
import com.lmax.disruptor.EventHandler;
import lombok.extern.slf4j.Slf4j;

/**
 * 消费者
 * user: pzy
 * date: 2025/4/28 17:31
 */
@Slf4j
public class DisEventHandler implements EventHandler<MessageModel> {

    @Override
    public void onEvent(MessageModel messageModel, long l, boolean b) {
        try {
            log.info("消费者处理消息开始");
            if (messageModel !=null) {
                log.info("消费者消费的信息是：{}",messageModel);
                DisHandler bean = SpringBeanUtils.getBean(messageModel.getBeanName(), DisHandler.class);
                bean.execute(messageModel.getMessage());
            }
        } catch (Exception e) {
            log.info("消费者处理消息失败",e);
        }finally {
            if (messageModel !=null) {
                messageModel.clear();
            }
        }
        log.info("消费者处理消息结束");
    }
}
