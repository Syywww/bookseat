package com.syw.bookseat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.syw.bookseat.common.OrderStatus;
import com.syw.bookseat.entity.CreditRecord;
import com.syw.bookseat.entity.OrderItem;
import com.syw.bookseat.entity.ReservationOrder;
import com.syw.bookseat.entity.SeatSlot;
import com.syw.bookseat.entity.SysUser;
import com.syw.bookseat.entity.TimeSlot;
import com.syw.bookseat.mapper.CreditRecordMapper;
import com.syw.bookseat.mapper.OrderItemMapper;
import com.syw.bookseat.mapper.ReservationOrderMapper;
import com.syw.bookseat.mapper.SeatSlotMapper;
import com.syw.bookseat.mapper.SysUserMapper;
import com.syw.bookseat.mapper.TimeSlotMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
public class CreditService {

    private final SysUserMapper userMapper;
    private final CreditRecordMapper creditMapper;
    private final ReservationOrderMapper orderMapper;
    private final OrderItemMapper itemMapper;
    private final TimeSlotMapper timeSlotMapper;
    private final SeatSlotMapper seatSlotMapper;
    private final int minScore;
    private final int noShowDeduct;

    public CreditService(SysUserMapper userMapper, CreditRecordMapper creditMapper,
                         ReservationOrderMapper orderMapper, OrderItemMapper itemMapper,
                         TimeSlotMapper timeSlotMapper, SeatSlotMapper seatSlotMapper,
                         @Value("${credit.min-score:80}") int minScore,
                         @Value("${credit.no-show-deduct:10}") int noShowDeduct) {
        this.userMapper = userMapper;
        this.creditMapper = creditMapper;
        this.orderMapper = orderMapper;
        this.itemMapper = itemMapper;
        this.timeSlotMapper = timeSlotMapper;
        this.seatSlotMapper = seatSlotMapper;
        this.minScore = minScore;
        this.noShowDeduct = noShowDeduct;
    }

    public int getScore(Long userId) {
        SysUser u = userMapper.selectById(userId);
        return u == null || u.getCreditScore() == null ? 0 : u.getCreditScore();
    }

    public int getMinScore() {
        return minScore;
    }

    public boolean canBook(Long userId) {
        return getScore(userId) >= minScore;
    }

    public List<CreditRecord> listRecords(Long userId) {
        return creditMapper.selectList(new LambdaQueryWrapper<CreditRecord>()
                .eq(CreditRecord::getUserId, userId)
                .orderByDesc(CreditRecord::getId));
    }

    @Transactional
    public int scanNoShowOrders() {
        List<ReservationOrder> paid = orderMapper.selectList(new LambdaQueryWrapper<ReservationOrder>()
                .eq(ReservationOrder::getStatus, OrderStatus.PAID)
                .orderByAsc(ReservationOrder::getId)
                .last("limit 200"));

        int count = 0;
        for (ReservationOrder order : paid) {
            if (!allSlotsEnded(order.getId())) {
                continue;
            }
            // 条件更新：只有仍是 PAID 的才能改成 NO_SHOW，防止重复判定/重复扣分
            int updated = orderMapper.update(null, new LambdaUpdateWrapper<ReservationOrder>()
                    .eq(ReservationOrder::getId, order.getId())
                    .eq(ReservationOrder::getStatus, OrderStatus.PAID)
                    .set(ReservationOrder::getStatus, OrderStatus.NO_SHOW));
            if (updated == 0) {
                continue;
            }

            seatSlotMapper.delete(new LambdaQueryWrapper<SeatSlot>()
                    .eq(SeatSlot::getOrderId, order.getId()));

            userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                    .eq(SysUser::getId, order.getUserId())
                    .setSql("credit_score = credit_score - " + noShowDeduct));

            CreditRecord record = new CreditRecord();
            record.setUserId(order.getUserId());
            record.setChangeValue(-noShowDeduct);
            record.setReason("爽约未核销");
            record.setBizId(order.getId());
            creditMapper.insert(record);

            count++;
            log.info("订单[{}]用户[{}]爽约未核销，信用分 -{}", order.getId(), order.getUserId(), noShowDeduct);
        }
        return count;
    }

    private boolean allSlotsEnded(Long orderId) {
        List<OrderItem> items = itemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, orderId));
        if (items.isEmpty()) {
            return false;
        }
        LocalDateTime now = LocalDateTime.now();
        for (OrderItem item : items) {
            TimeSlot slot = timeSlotMapper.selectById(item.getSlotId());
            if (slot == null) {
                continue;
            }
            LocalDateTime end = LocalDateTime.of(slot.getSlotDate(), slot.getEndTime());
            if (end.isAfter(now)) {
                return false;
            }
        }
        return true;
    }
}
