package com.couple.aiapp.booking;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 钓台预订核心业务逻辑（MySQL 持久化版）。
 *
 * <p>数据模型：</p>
 * <ul>
 *     <li>钓位（{@link Spot}）：钓台的库存单位，状态为 FREE / BOOKED；</li>
 *     <li>订单（{@link Order}）：顾客预订记录，状态为 BOOKED / CANCELLED。</li>
 * </ul>
 */
@Service
public class BookingService {

    private final SpotRepository spotRepository;
    private final OrderRepository orderRepository;

    public BookingService(SpotRepository spotRepository, OrderRepository orderRepository) {
        this.spotRepository = spotRepository;
        this.orderRepository = orderRepository;
    }

    /** 总钓位数。 */
    public int totalSpots() {
        return (int) spotRepository.count();
    }

    /** 当前空闲（可预订）的钓位列表，按钓位号升序。 */
    @Transactional(readOnly = true)
    public List<Spot> availableSpots() {
        return spotRepository.findByStatusOrderByNumberAsc(SpotStatus.FREE);
    }

    /** 预订一个空闲钓位，返回生成的订单；无空位或参数非法时抛出 {@link IllegalArgumentException}。 */
    @Transactional
    public Order book(String customerName, String phone, String date) {
        if (customerName == null || customerName.isBlank()) {
            throw new IllegalArgumentException("顾客姓名不能为空");
        }
        if (phone == null || phone.isBlank()) {
            throw new IllegalArgumentException("手机号不能为空");
        }

        LocalDate bookingDate;
        try {
            bookingDate = LocalDate.parse(date);
        } catch (Exception e) {
            throw new IllegalArgumentException("日期格式不正确，请使用 yyyy-MM-dd");
        }
        if (bookingDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("预订日期不能早于今天");
        }

        Spot spot = spotRepository.findByStatusOrderByNumberAsc(SpotStatus.FREE)
                .stream()
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("当前没有空闲钓位，无法预订"));

        spot.setStatus(SpotStatus.BOOKED);
        spotRepository.save(spot);

        String orderNo = generateOrderNo(bookingDate);
        Order order = new Order(orderNo, spot.getNumber(), customerName.trim(), phone.trim(),
                bookingDate, LocalDateTime.now());
        return orderRepository.save(order);
    }

    /** 取消订单并释放对应钓位；订单不存在或已取消时抛出异常。 */
    @Transactional
    public Order cancel(String orderNo) {
        Order order = orderRepository.findByOrderNo(orderNo.trim())
                .orElseThrow(() -> new IllegalArgumentException("未找到订单 " + orderNo));
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new IllegalArgumentException("订单 " + orderNo + " 已经是取消状态");
        }
        order.setStatus(OrderStatus.CANCELLED);
        orderRepository.save(order);

        spotRepository.findById(order.getSpotNumber()).ifPresent(spot -> {
            spot.setStatus(SpotStatus.FREE);
            spotRepository.save(spot);
        });
        return order;
    }

    /** 按订单号查询订单；不存在时抛出异常。 */
    @Transactional(readOnly = true)
    public Order findOrder(String orderNo) {
        return orderRepository.findByOrderNo(orderNo.trim())
                .orElseThrow(() -> new IllegalArgumentException("未找到订单 " + orderNo));
    }

    /**
     * 生成对外订单号：D + 预订日期(yyyyMMdd) + "-" + 当日序号(3 位)。
     *
     * <p>序号 = 该日期已有订单数 + 1。单机单用户场景够用；若以后并发下单，
     * 需改为数据库自增序列或加分布式 ID 生成，避免撞号（{@code order_no} 有唯一索引兜底）。</p>
     */
    private String generateOrderNo(LocalDate date) {
        String datePart = date.toString().replace("-", "");
        long seq = orderRepository.countByBookingDate(date) + 1;
        return "D" + datePart + "-" + String.format("%03d", seq);
    }
}
