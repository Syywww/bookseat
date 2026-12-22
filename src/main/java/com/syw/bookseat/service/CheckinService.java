package com.syw.bookseat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.syw.bookseat.common.OrderStatus;
import com.syw.bookseat.entity.CheckinRecord;
import com.syw.bookseat.entity.ReservationOrder;
import com.syw.bookseat.entity.SeatSlot;
import com.syw.bookseat.mapper.CheckinRecordMapper;
import com.syw.bookseat.mapper.ReservationOrderMapper;
import com.syw.bookseat.mapper.SeatSlotMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CheckinService {

    private final ReservationOrderMapper orderMapper;
    private final SeatSlotMapper seatSlotMapper;
    private final CheckinRecordMapper checkinMapper;
    private final String secret;

    public CheckinService(ReservationOrderMapper orderMapper,
                          SeatSlotMapper seatSlotMapper,
                          CheckinRecordMapper checkinMapper,
                          @Value("${checkin.secret:bookseat-checkin-secret-2026}") String secret) {
        this.orderMapper = orderMapper;
        this.seatSlotMapper = seatSlotMapper;
        this.checkinMapper = checkinMapper;
        this.secret = secret;
    }

    public Map<String, Object> getCode(Long userId, Long orderId) {
        ReservationOrder order = getOwned(userId, orderId);
        if (!OrderStatus.PAID.equals(order.getStatus())) {
            throw new IllegalArgumentException("仅已支付订单可取座");
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("orderId", order.getId());
        m.put("code", expectedCode(order));
        return m;
    }

    @Transactional
    public Map<String, Object> checkin(Long userId, Long orderId, String code) {
        ReservationOrder order = getOwned(userId, orderId);
        if (OrderStatus.CHECKED_IN.equals(order.getStatus())) {
            return result(order, true);
        }
        if (!OrderStatus.PAID.equals(order.getStatus())) {
            throw new IllegalArgumentException("当前订单状态不可核销");
        }
        if (code == null || !expectedCode(order).equals(code.trim())) {
            throw new IllegalArgumentException("取座码错误");
        }

        order.setStatus(OrderStatus.CHECKED_IN);
        orderMapper.updateById(order);

        List<SeatSlot> rows = seatSlotMapper.selectList(new LambdaQueryWrapper<SeatSlot>()
                .eq(SeatSlot::getOrderId, orderId));
        for (SeatSlot row : rows) {
            row.setStatus("CHECKED_IN");
            seatSlotMapper.updateById(row);
        }

        CheckinRecord record = new CheckinRecord();
        record.setOrderId(orderId);
        record.setUserId(userId);
        record.setCheckinCode(code.trim());
        record.setCheckedAt(LocalDateTime.now());
        checkinMapper.insert(record);

        return result(order, false);
    }

    private ReservationOrder getOwned(Long userId, Long orderId) {
        ReservationOrder order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new IllegalArgumentException("订单不存在");
        }
        if (!order.getUserId().equals(userId)) {
            throw new SecurityException("无权操作该订单");
        }
        return order;
    }

    /** 取座码 = HMAC-SHA256(订单id:订单号) 取前 4 字节转 6 位数字，同一订单永远相同 */
    private String expectedCode(ReservationOrder order) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] h = mac.doFinal((order.getId() + ":" + order.getOrderNo()).getBytes(StandardCharsets.UTF_8));
            int v = ((h[0] & 0xFF) << 24) | ((h[1] & 0xFF) << 16) | ((h[2] & 0xFF) << 8) | (h[3] & 0xFF);
            return String.format("%06d", (v & 0x7fffffff) % 1000000);
        } catch (Exception e) {
            throw new IllegalStateException("生成取座码失败", e);
        }
    }

    private Map<String, Object> result(ReservationOrder order, boolean existed) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("orderId", order.getId());
        m.put("status", order.getStatus());
        m.put("existed", existed);
        return m;
    }
}
