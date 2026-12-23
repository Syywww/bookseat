package com.syw.bookseat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.syw.bookseat.common.OrderStatus;
import com.syw.bookseat.dto.CreateOrderRequest;
import com.syw.bookseat.entity.Area;
import com.syw.bookseat.entity.OrderItem;
import com.syw.bookseat.entity.PaymentRecord;
import com.syw.bookseat.entity.ReservationOrder;
import com.syw.bookseat.entity.Seat;
import com.syw.bookseat.entity.SeatSlot;
import com.syw.bookseat.entity.TimeSlot;
import com.syw.bookseat.mapper.AreaMapper;
import com.syw.bookseat.mapper.OrderItemMapper;
import com.syw.bookseat.mapper.PaymentRecordMapper;
import com.syw.bookseat.mapper.ReservationOrderMapper;
import com.syw.bookseat.mapper.SeatMapper;
import com.syw.bookseat.mapper.SeatSlotMapper;
import com.syw.bookseat.mapper.TimeSlotMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class OrderService {

    private static final BigDecimal UNIT_PRICE = new BigDecimal("2.00");

    private final ReservationOrderMapper orderMapper;
    private final OrderItemMapper itemMapper;
    private final SeatSlotMapper seatSlotMapper;
    private final PaymentRecordMapper paymentMapper;
    private final SeatMapper seatMapper;
    private final AreaMapper areaMapper;
    private final TimeSlotMapper timeSlotMapper;
    private final SeatLockService seatLockService;
    private final WaitlistService waitlistService;
    private final CreditService creditService;
    private final long expireMinutes;

    public OrderService(ReservationOrderMapper orderMapper,
                        OrderItemMapper itemMapper,
                        SeatSlotMapper seatSlotMapper,
                        PaymentRecordMapper paymentMapper,
                        SeatMapper seatMapper,
                        AreaMapper areaMapper,
                        TimeSlotMapper timeSlotMapper,
                        SeatLockService seatLockService,
                        WaitlistService waitlistService,
                        CreditService creditService,
                        @Value("${order.expire-minutes:15}") long expireMinutes) {
        this.orderMapper = orderMapper;
        this.itemMapper = itemMapper;
        this.seatSlotMapper = seatSlotMapper;
        this.paymentMapper = paymentMapper;
        this.seatMapper = seatMapper;
        this.areaMapper = areaMapper;
        this.timeSlotMapper = timeSlotMapper;
        this.seatLockService = seatLockService;
        this.waitlistService = waitlistService;
        this.creditService = creditService;
        this.expireMinutes = expireMinutes;
    }

    @Transactional
    public Map<String, Object> create(Long userId, CreateOrderRequest req) {
        if (req.getSeatId() == null || req.getSlotIds() == null || req.getSlotIds().isEmpty()) {
            throw new IllegalArgumentException("座位和时段不能为空");
        }
        if (req.getRequestId() == null || req.getRequestId().isBlank()) {
            req.setRequestId(UUID.randomUUID().toString());
        }

        ReservationOrder existed = orderMapper.selectOne(new LambdaQueryWrapper<ReservationOrder>()
                .eq(ReservationOrder::getRequestId, req.getRequestId()));
        if (existed != null) {
            return toResult(existed, true);
        }

        if (!creditService.canBook(userId)) {
            throw new IllegalArgumentException("信用分过低，暂不能预约");
        }

        Seat seat = seatMapper.selectById(req.getSeatId());
        if (seat == null || seat.getStatus() == null || seat.getStatus() == 0) {
            throw new IllegalArgumentException("座位不存在或已停用");
        }
        Area area = areaMapper.selectById(seat.getAreaId());
        if (area == null) {
            throw new IllegalArgumentException("区域不存在");
        }
        Long venueId = area.getVenueId();

        List<Long> slotIds = req.getSlotIds().stream().distinct().toList();
        List<TimeSlot> slots = new ArrayList<>();
        for (Long slotId : slotIds) {
            TimeSlot slot = timeSlotMapper.selectById(slotId);
            if (slot == null || !venueId.equals(slot.getVenueId())) {
                throw new IllegalArgumentException("时段不存在或不属于该场馆");
            }
            slots.add(slot);
        }

        Long occupied = seatSlotMapper.selectCount(new LambdaQueryWrapper<SeatSlot>()
                .eq(SeatSlot::getSeatId, seat.getId())
                .in(SeatSlot::getSlotId, slotIds));
        if (occupied != null && occupied > 0) {
            throw new IllegalStateException("座位已被占用");
        }

        List<String> slotKeys = slotIds.stream().map(String::valueOf).toList();
        boolean locked = seatLockService.lock(seat.getId(), slotKeys, req.getRequestId());
        if (!locked) {
            throw new IllegalStateException("座位已被占用");
        }

        ReservationOrder order = new ReservationOrder();
        order.setOrderNo(genOrderNo());
        order.setRequestId(req.getRequestId());
        order.setUserId(userId);
        order.setVenueId(venueId);
        order.setTotalAmount(UNIT_PRICE.multiply(BigDecimal.valueOf(slots.size())));
        order.setStatus(OrderStatus.CREATED);
        order.setExpireAt(LocalDateTime.now().plusMinutes(expireMinutes));
        orderMapper.insert(order);

        for (TimeSlot slot : slots) {
            OrderItem item = new OrderItem();
            item.setOrderId(order.getId());
            item.setSeatId(seat.getId());
            item.setSlotId(slot.getId());
            item.setPrice(UNIT_PRICE);
            itemMapper.insert(item);

            SeatSlot ss = new SeatSlot();
            ss.setSeatId(seat.getId());
            ss.setSlotId(slot.getId());
            ss.setStatus("HELD");
            ss.setOrderId(order.getId());
            ss.setVersion(0);
            seatSlotMapper.insert(ss);
        }

        return toResult(order, false);
    }

    @Transactional
    public Map<String, Object> pay(Long userId, Long orderId) {
        ReservationOrder order = getOwned(userId, orderId);
        if (OrderStatus.PAID.equals(order.getStatus())) {
            return toResult(order, true);
        }
        if (!OrderStatus.CREATED.equals(order.getStatus())) {
            throw new IllegalArgumentException("当前订单状态不可支付");
        }
        if (LocalDateTime.now().isAfter(order.getExpireAt())) {
            throw new IllegalArgumentException("订单已超时，请重新下单");
        }

        order.setStatus(OrderStatus.PAID);
        order.setPaidAt(LocalDateTime.now());
        orderMapper.updateById(order);

        List<SeatSlot> rows = seatSlotMapper.selectList(new LambdaQueryWrapper<SeatSlot>()
                .eq(SeatSlot::getOrderId, orderId));
        for (SeatSlot row : rows) {
            row.setStatus("RESERVED");
            seatSlotMapper.updateById(row);
        }

        PaymentRecord pay = new PaymentRecord();
        pay.setOrderId(orderId);
        pay.setAmount(order.getTotalAmount());
        pay.setPayType("MOCK");
        pay.setStatus("SUCCESS");
        pay.setTransactionNo("MOCK" + System.currentTimeMillis());
        paymentMapper.insert(pay);

        return toResult(order, false);
    }

    @Transactional
    public Map<String, Object> cancel(Long userId, Long orderId) {
        ReservationOrder order = getOwned(userId, orderId);
        if (OrderStatus.CANCELLED.equals(order.getStatus())) {
            return toResult(order, true);
        }
        if (!OrderStatus.CREATED.equals(order.getStatus())) {
            throw new IllegalArgumentException("仅待支付订单可取消");
        }

        order.setStatus(OrderStatus.CANCELLED);
        orderMapper.updateById(order);

        List<OrderItem> items = itemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, orderId));
        seatSlotMapper.delete(new LambdaQueryWrapper<SeatSlot>().eq(SeatSlot::getOrderId, orderId));

        if (!items.isEmpty()) {
            List<String> slotKeys = items.stream().map(i -> String.valueOf(i.getSlotId())).toList();
            seatLockService.release(items.get(0).getSeatId(), slotKeys, order.getRequestId());
            for (OrderItem item : items) {
                waitlistService.offerNext(item.getSeatId(), item.getSlotId());
            }
        }
        return toResult(order, false);
    }

    public List<ReservationOrder> listMy(Long userId) {
        return orderMapper.selectList(new LambdaQueryWrapper<ReservationOrder>()
                .eq(ReservationOrder::getUserId, userId).orderByDesc(ReservationOrder::getId));
    }

    public Map<String, Object> detail(Long userId, Long orderId) {
        ReservationOrder order = getOwned(userId, orderId);
        List<OrderItem> items = itemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, orderId));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("order", order);
        result.put("items", items);
        return result;
    }

    @Transactional
    public int releaseTimeoutOrders() {
        LocalDateTime now = LocalDateTime.now();
        List<ReservationOrder> expired = orderMapper.selectList(new LambdaQueryWrapper<ReservationOrder>()
                .eq(ReservationOrder::getStatus, OrderStatus.CREATED)
                .lt(ReservationOrder::getExpireAt, now)
                .orderByAsc(ReservationOrder::getId)
                .last("limit 200"));

        int released = 0;
        for (ReservationOrder order : expired) {
            // 条件更新：只有仍是 CREATED 的才能改成 TIMEOUT，重复执行/并发执行只有一个能成功
            int updated = orderMapper.update(null, new LambdaUpdateWrapper<ReservationOrder>()
                    .eq(ReservationOrder::getId, order.getId())
                    .eq(ReservationOrder::getStatus, OrderStatus.CREATED)
                    .set(ReservationOrder::getStatus, OrderStatus.TIMEOUT));
            if (updated == 0) {
                continue;
            }

            List<OrderItem> items = itemMapper.selectList(
                    new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, order.getId()));
            seatSlotMapper.delete(
                    new LambdaQueryWrapper<SeatSlot>().eq(SeatSlot::getOrderId, order.getId()));

            if (!items.isEmpty()) {
                List<String> slotKeys = items.stream().map(i -> String.valueOf(i.getSlotId())).toList();
                seatLockService.release(items.get(0).getSeatId(), slotKeys, order.getRequestId());
                for (OrderItem item : items) {
                    waitlistService.offerNext(item.getSeatId(), item.getSlotId());
                }
            }
            released++;
        }
        return released;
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

    private Map<String, Object> toResult(ReservationOrder order, boolean existed) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("orderId", order.getId());
        m.put("orderNo", order.getOrderNo());
        m.put("status", order.getStatus());
        m.put("totalAmount", order.getTotalAmount());
        m.put("expireAt", order.getExpireAt());
        m.put("existed", existed);
        return m;
    }

    private String genOrderNo() {
        return "BS" + System.currentTimeMillis()
                + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
    }
}
