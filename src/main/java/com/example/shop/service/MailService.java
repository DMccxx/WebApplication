package com.example.shop.service;

import com.example.shop.entity.Orders;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/** 邮件服务：支付成功后发送确认邮件。未配置 SMTP 时降级为模拟发送并写入日志。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MailService {
    private final JavaMailSender mailSender;
    private final LogService logService;

    @Value("${spring.mail.username:}")
    private String fromAddress;

    public void sendOrderConfirm(Orders order) {
        String to = order.getEmail();
        if (to == null || to.isBlank()) return;
        String subject = "【购物网站】订单 " + order.getOrderNo() + " 支付成功确认";
        String text = "尊敬的 " + order.getUsername() + "：\n\n"
                + "您的订单已支付成功，我们已收到货款，将尽快为您发货。\n"
                + "订单编号：" + order.getOrderNo() + "\n"
                + "订单金额：￥" + order.getTotalAmount() + "\n"
                + "收货信息：" + order.getReceiverName() + " " + order.getReceiverPhone()
                + " " + order.getReceiverAddress() + "\n\n感谢您的惠顾！";
        if (fromAddress.isBlank()) {
            log.info("[模拟邮件] 收件人={} 主题={} 内容={}", to, subject, text.replace("\n", " "));
            logService.record(order.getUserId(), order.getUsername(), "ORDER", "MAIL_SIMULATED",
                    "模拟发送确认邮件至 " + to);
            return;
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(fromAddress);
            msg.setTo(to);
            msg.setSubject(subject);
            msg.setText(text);
            mailSender.send(msg);
            logService.record(order.getUserId(), order.getUsername(), "ORDER", "MAIL_SENT", "发送确认邮件至 " + to);
        } catch (Exception e) {
            log.warn("确认邮件发送失败，降级为模拟：{}", e.getMessage());
            logService.record(order.getUserId(), order.getUsername(), "ORDER", "MAIL_FAILED", "邮件发送失败：" + e.getMessage());
        }
    }
}
