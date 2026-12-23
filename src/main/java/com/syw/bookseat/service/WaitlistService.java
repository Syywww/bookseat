package com.syw.bookseat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.syw.bookseat.dto.WaitlistJoinRequest;
import com.syw.bookseat.entity.Seat;
import com.syw.bookseat.entity.SeatSlot;
import com.syw.bookseat.entity.TimeSlot;
import com.syw.bookseat.entity.WaitlistEntry;
import com.syw.bookseat.mapper.SeatMapper;
import com.syw.bookseat.mapper.SeatSlotMapper;
import com.syw.bookseat.mapper.TimeSlotMapper;
import com.syw.bookseat.mapper.WaitlistEntryMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class WaitlistService {

    private static final int OFFER_MINUTES = 10;

    private final WaitlistEntryMapper waitlistMapper;
    private final SeatMapper seatMapper;
    private final TimeSlotMapper timeSlotMapper;
    private final SeatSlotMapper seatSlotMapper;

    public WaitlistService(WaitlistEntryMapper waitlistMapper, SeatMapper seatMapper,
                           TimeSlotMapper timeSlotMapper, SeatSlotMapper seatSlotMapper) {
        this.waitlistMapper = waitlistMapper;
        this.seatMapper = seatMapper;
        this.timeSlotMapper = timeSlotMapper;
        this.seatSlotMapper = seatSlotMapper;
    }

    public Map<String, Object> join(Long userId, WaitlistJoinRequest req) {
        if (req.getSeatId() == null || req.getSlotId() == null) {
            throw new IllegalArgumentException("座位和时段不能为空");
        }
        Seat seat = seatMapper.selectById(req.getSeatId());
        if (seat == null || seat.getStatus() == null || seat.getStatus() == 0) {
            throw new IllegalArgumentException("座位不存在或已停用");
        }
        TimeSlot slot = timeSlotMapper.selectById(req.getSlotId());
        if (slot == null) {
            throw new IllegalArgumentException("时段不存在");
        }

        Long occupied = seatSlotMapper.selectCount(new LambdaQueryWrapper<SeatSlot>()
                .eq(SeatSlot::getSeatId, req.getSeatId())
                .eq(SeatSlot::getSlotId, req.getSlotId()));
        if (occupied == null || occupied == 0) {
            throw new IllegalArgumentException("该座位时段可预约，无需候补");
        }

        WaitlistEntry existed = waitlistMapper.selectOne(new LambdaQueryWrapper<WaitlistEntry>()
                .eq(WaitlistEntry::getUserId, userId)
                .eq(WaitlistEntry::getSeatId, req.getSeatId())
                .eq(WaitlistEntry::getSlotId, req.getSlotId())
                .in(WaitlistEntry::getStatus, List.of("WAITING", "OFFERED"))
                .last("limit 1"));
        if (existed != null) {
            return toResult(existed, true);
        }

        WaitlistEntry entry = new WaitlistEntry();
        entry.setUserId(userId);
        entry.setSeatId(req.getSeatId());
        entry.setSlotId(req.getSlotId());
        entry.setStatus("WAITING");
        entry.setEnqueueAt(LocalDateTime.now());
        waitlistMapper.insert(entry);
        return toResult(entry, false);
    }

    public List<WaitlistEntry> listMy(Long userId) {
        return waitlistMapper.selectList(new LambdaQueryWrapper<WaitlistEntry>()
                .eq(WaitlistEntry::getUserId, userId)
                .orderByDesc(WaitlistEntry::getId));
    }

    public Map<String, Object> cancel(Long userId, Long id) {
        WaitlistEntry entry = waitlistMapper.selectById(id);
        if (entry == null) {
            throw new IllegalArgumentException("候补记录不存在");
        }
        if (!entry.getUserId().equals(userId)) {
            throw new SecurityException("无权操作该候补");
        }
        if ("CANCELLED".equals(entry.getStatus())) {
            return toResult(entry, true);
        }
        if (!"WAITING".equals(entry.getStatus())) {
            throw new IllegalArgumentException("当前状态不可取消");
        }
        entry.setStatus("CANCELLED");
        waitlistMapper.updateById(entry);
        return toResult(entry, false);
    }

    /** 座位释放后调用：给队首一个限时补位机会 */
    public WaitlistEntry offerNext(Long seatId, Long slotId) {
        Long occupied = seatSlotMapper.selectCount(new LambdaQueryWrapper<SeatSlot>()
                .eq(SeatSlot::getSeatId, seatId)
                .eq(SeatSlot::getSlotId, slotId));
        if (occupied != null && occupied > 0) {
            return null;
        }
        for (int attempt = 0; attempt < 3; attempt++) {
            WaitlistEntry head = waitlistMapper.selectOne(new LambdaQueryWrapper<WaitlistEntry>()
                    .eq(WaitlistEntry::getSeatId, seatId)
                    .eq(WaitlistEntry::getSlotId, slotId)
                    .eq(WaitlistEntry::getStatus, "WAITING")
                    .orderByAsc(WaitlistEntry::getEnqueueAt)
                    .orderByAsc(WaitlistEntry::getId)
                    .last("limit 1"));
            if (head == null) {
                return null;
            }

            // 条件更新：同一时刻只有一个执行者能把队首从 WAITING 改成 OFFERED
            int updated = waitlistMapper.update(null, new LambdaUpdateWrapper<WaitlistEntry>()
                    .eq(WaitlistEntry::getId, head.getId())
                    .eq(WaitlistEntry::getStatus, "WAITING")
                    .set(WaitlistEntry::getStatus, "OFFERED")
                    .set(WaitlistEntry::getExpireAt, LocalDateTime.now().plusMinutes(OFFER_MINUTES)));
            if (updated == 1) {
                log.info("座位[{}]时段[{}]已补位给候补[{}] 用户[{}]",
                        seatId, slotId, head.getId(), head.getUserId());
                return head;
            }
        }
        return null;
    }

    /** 补位超时未确认：标记 EXPIRED，并把座位补下一位 */
    public int expireOffers() {
        List<WaitlistEntry> expired = waitlistMapper.selectList(new LambdaQueryWrapper<WaitlistEntry>()
                .eq(WaitlistEntry::getStatus, "OFFERED")
                .lt(WaitlistEntry::getExpireAt, LocalDateTime.now())
                .orderByAsc(WaitlistEntry::getId)
                .last("limit 200"));

        int count = 0;
        for (WaitlistEntry e : expired) {
            int updated = waitlistMapper.update(null, new LambdaUpdateWrapper<WaitlistEntry>()
                    .eq(WaitlistEntry::getId, e.getId())
                    .eq(WaitlistEntry::getStatus, "OFFERED")
                    .set(WaitlistEntry::getStatus, "EXPIRED"));
            if (updated == 0) {
                continue;
            }
            count++;
            log.info("候补[{}]补位超时，已失效，顺延下一位", e.getId());
            offerNext(e.getSeatId(), e.getSlotId());
        }
        return count;
    }

    public WaitlistEntry getEntry(Long id) {
        WaitlistEntry entry = waitlistMapper.selectById(id);
        if (entry == null) {
            throw new IllegalArgumentException("候补记录不存在");
        }
        return entry;
    }

    public void markConfirmed(Long id) {
        waitlistMapper.update(null, new LambdaUpdateWrapper<WaitlistEntry>()
                .eq(WaitlistEntry::getId, id)
                .eq(WaitlistEntry::getStatus, "OFFERED")
                .set(WaitlistEntry::getStatus, "CONFIRMED"));
    }

    public void markExpired(Long id) {
        waitlistMapper.update(null, new LambdaUpdateWrapper<WaitlistEntry>()
                .eq(WaitlistEntry::getId, id)
                .eq(WaitlistEntry::getStatus, "OFFERED")
                .set(WaitlistEntry::getStatus, "EXPIRED"));
    }

    private Map<String, Object> toResult(WaitlistEntry entry, boolean existed) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("entryId", entry.getId());
        m.put("status", entry.getStatus());
        m.put("expireAt", entry.getExpireAt());
        m.put("existed", existed);
        return m;
    }
}
