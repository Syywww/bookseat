package com.syw.bookseat.job;

import com.syw.bookseat.service.WaitlistService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class WaitlistTimeoutJob {

    private final WaitlistService waitlistService;

    public WaitlistTimeoutJob(WaitlistService waitlistService) {
        this.waitlistService = waitlistService;
    }

    @Scheduled(fixedDelayString = "${waitlist.scan-ms:60000}")
    public void scan() {
        int count = waitlistService.expireOffers();
        if (count > 0) {
            log.info("候补补位超时处理 {} 笔", count);
        }
    }
}
