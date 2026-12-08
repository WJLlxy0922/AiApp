package com.couple.aiapp.booking;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

/**
 * 暴露给大模型的「工具」层：把 {@link BookingService} 的业务能力，
 * 以 {@code @Tool} 方法的形式提供给 AI，让模型在对话中主动调用。
 *
 * <p>每个方法返回一段中文文本，会作为工具执行结果回传给模型，
 * 模型再据此组织自然语言回复。</p>
 */
@Component
public class BookingTools {

    private final BookingService bookingService;

    public BookingTools(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @Tool(name = "query_available_spots",
            description = "查询钓台当前的空闲钓位数量，以及具体的空闲钓位号")
    public String queryAvailableSpots() {
        List<Spot> free = bookingService.availableSpots();
        if (free.isEmpty()) {
            return "当前没有空闲钓位（已全部订满），共 " + bookingService.totalSpots() + " 个钓位。";
        }
        String numbers = free.stream()
                .map(s -> s.getNumber() + "号")
                .collect(Collectors.joining("、"));
        return "总钓位 " + bookingService.totalSpots() + " 个，当前空闲 "
                + free.size() + " 个，空闲钓位号：" + numbers + "。";
    }

    @Tool(name = "book_spot",
            description = "为顾客预订一个空闲钓位。需要顾客姓名、手机号、预订日期(格式 yyyy-MM-dd)。")
    public String bookSpot(
            @ToolParam(description = "顾客姓名") String customerName,
            @ToolParam(description = "顾客手机号") String phone,
            @ToolParam(description = "预订日期，格式 yyyy-MM-dd") String date) {
        try {
            Order order = bookingService.book(customerName, phone, date);
            return "预订成功。订单号：" + order.getOrderNo()
                    + "，钓位：" + order.getSpotNumber() + "号"
                    + "，顾客：" + order.getCustomerName()
                    + "，日期：" + order.getBookingDate() + "。";
        } catch (IllegalArgumentException e) {
            return "预订失败：" + e.getMessage();
        }
    }

    @Tool(name = "cancel_order",
            description = "按订单号取消一个已预订的订单，释放对应钓位。")
    public String cancelOrder(@ToolParam(description = "订单号") String orderNo) {
        try {
            Order order = bookingService.cancel(orderNo);
            return "已取消订单 " + order.getOrderNo() + "，钓位 " + order.getSpotNumber() + "号已释放。";
        } catch (IllegalArgumentException e) {
            return "取消失败：" + e.getMessage();
        }
    }

    @Tool(name = "query_order",
            description = "按订单号查询订单的预订状态与详情。")
    public String queryOrder(@ToolParam(description = "订单号") String orderNo) {
        try {
            Order order = bookingService.findOrder(orderNo);
            return "订单号：" + order.getOrderNo()
                    + "，钓位：" + order.getSpotNumber() + "号"
                    + "，顾客：" + order.getCustomerName()
                    + "，手机号：" + order.getPhone()
                    + "，日期：" + order.getBookingDate()
                    + "，状态：" + order.getStatus();
        } catch (IllegalArgumentException e) {
            return "查询失败：" + e.getMessage();
        }
    }
}
