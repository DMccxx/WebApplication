package com.example.shop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.shop.entity.Orders;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface OrderMapper extends BaseMapper<Orders> {

    /** 已付款订单总销售额 */
    @Select("SELECT IFNULL(SUM(total_amount), 0) FROM orders WHERE status IN ('PAID','SHIPPED','COMPLETED')")
    BigDecimal sumSales();

    /** 已付款订单数 */
    @Select("SELECT COUNT(*) FROM orders WHERE status IN ('PAID','SHIPPED','COMPLETED')")
    Long countPaidOrders();

    /** 全部订单数 */
    @Select("SELECT COUNT(*) FROM orders")
    Long countAllOrders();

    /** 热销商品 TOP5 */
    @Select("SELECT oi.product_name AS name, SUM(oi.quantity) AS qty, SUM(oi.subtotal) AS amount " +
            "FROM order_item oi JOIN orders o ON oi.order_id = o.id " +
            "WHERE o.status IN ('PAID','SHIPPED','COMPLETED') " +
            "GROUP BY oi.product_id, oi.product_name ORDER BY qty DESC LIMIT 5")
    List<Map<String, Object>> hotProducts();

    /** 近 7 天销售趋势 */
    @Select("SELECT DATE_FORMAT(create_time, '%Y-%m-%d') AS day, SUM(total_amount) AS amount, COUNT(*) AS cnt " +
            "FROM orders WHERE status IN ('PAID','SHIPPED','COMPLETED') " +
            "GROUP BY DATE_FORMAT(create_time, '%Y-%m-%d') ORDER BY day DESC LIMIT 7")
    List<Map<String, Object>> dailySales();
}
