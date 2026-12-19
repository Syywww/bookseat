package com.syw.bookseat.job;

import com.syw.bookseat.service.OrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class OrderTimeoutJob {

    private final OrderService orderService;

    public OrderTimeoutJob(OrderService orderService) {
        this.orderService = orderService;
    }

    @Scheduled(fixedDelayString = "${order.timeout-scan-ms:60000}")
    public void releaseTimeoutOrders() {
        int count = orderService.releaseTimeoutOrders();
        if (count > 0) {
            log.info("超时订单释放完成，共 {} 笔", count);
        }
    }
}
