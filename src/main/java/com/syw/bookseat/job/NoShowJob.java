package com.syw.bookseat.job;

import com.syw.bookseat.service.CreditService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class NoShowJob {

    private final CreditService creditService;

    public NoShowJob(CreditService creditService) {
        this.creditService = creditService;
    }

    @Scheduled(fixedDelayString = "${credit.scan-ms:60000}")
    public void scan() {
        int count = creditService.scanNoShowOrders();
        if (count > 0) {
            log.info("爽约判定完成，共 {} 笔", count);
        }
    }
}
