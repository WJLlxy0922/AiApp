package com.couple.aiapp.booking;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.stereotype.Service;

/**
 * 钓台预订核心业务逻辑。
 *
 * <p>数据模型：</p>
 * <ul>
 *     <li>钓位（{@link Spot}）：钓台的库存单位，状态为 FREE / BOOKED；</li>
 *     <li>订单（{@link Order}）：顾客预订记录，状态为 BOOKED / CANCELLED。</li>
 * </ul>
 *
 * <p>当前为内存实现，应用重启后数据会清空。后续要持久化时，
 * 把这里的数据结构替换为数据库访问即可，对外方法签名保持不变。</p>
 */
@Service
public class BookingService {

    /** 钓台总钓位数。 */
    private static final int TOTAL_SPOTS = 12;

    private final Map<Integer, Spot> spots = new LinkedHashMap<>();
    private final Map<String, Order> orders = new LinkedHashMap<>();
    private final AtomicInteger orderSeq = new AtomicInteger(1);

    public BookingService() {
        for (int i = 1; i <= TOTAL_SPOTS; i++) {
            spots.put(i, new Spot(i));
        }
    }

    /** 总钓位数。 */
    public int totalSpots() {
        return TOTAL_SPOTS;
    }

    /** 当前空闲（可预订）的钓位列表，按钓位号升序。 */
    public synchronized List<Spot> availableSpots() {
        return spots.values().stream()
                .filter(s -> s.getStatus() == SpotStatus.FREE)
                .sorted(Comparator.comparingInt(Spot::getNumber))
                .toList();
    }

    /** 预订一个空闲钓位，返回生成的订单；无空位或参数非法时抛出 {@link IllegalArgumentException}。 */
    public synchronized Order book(String customerName, String phone, String date) {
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

        Spot spot = spots.values().stream()
                .filter(s -> s.getStatus() == SpotStatus.FREE)
                .sorted(Comparator.comparingInt(Spot::getNumber))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("当前没有空闲钓位，无法预订"));

        spot.setStatus(SpotStatus.BOOKED);
        String id = generateOrderId(bookingDate);
        Order order = new Order(id, spot.getNumber(), customerName.trim(), phone.trim(),
                bookingDate, LocalDateTime.now());
        orders.put(id, order);
        return order;
    }

    /** 取消订单并释放对应钓位；订单不存在或已取消时抛出异常。 */
    public synchronized Order cancel(String orderId) {
        Order order = requireOrder(orderId);
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new IllegalArgumentException("订单 " + orderId + " 已经是取消状态");
        }
        order.setStatus(OrderStatus.CANCELLED);
        Spot spot = spots.get(order.getSpotNumber());
        if (spot != null) {
            spot.setStatus(SpotStatus.FREE);
        }
        return order;
    }

    /** 按订单号查询订单；不存在时抛出异常。 */
    public synchronized Order findOrder(String orderId) {
        return requireOrder(orderId);
    }

    private Order requireOrder(String orderId) {
        if (orderId == null || orderId.isBlank()) {
            throw new IllegalArgumentException("订单号不能为空");
        }
        Order order = orders.get(orderId.trim());
        if (order == null) {
            throw new IllegalArgumentException("未找到订单 " + orderId);
        }
        return order;
    }

    private String generateOrderId(LocalDate date) {
        String datePart = date.toString().replace("-", "");
        return "D" + datePart + "-" + String.format("%03d", orderSeq.getAndIncrement());
    }
}
