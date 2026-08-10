package com.jdk21.config.disruptor;

import com.lmax.disruptor.EventFactory;
import lombok.extern.slf4j.Slf4j;

/**
 * user: pzy
 * date: 2025/4/28 17:23
 */
@Slf4j
public class DisEventFactory implements EventFactory<MessageModel> {


    @Override
    public MessageModel newInstance() {
        return new MessageModel();
    }
}
