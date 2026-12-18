package com.miapp.movilidad.config;
import com.miapp.movilidad.service.impl.TelegramBotService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
@Component public class TelegramPolling { private final TelegramBotService bot; public TelegramPolling(TelegramBotService bot){this.bot=bot;} @Scheduled(fixedDelay=3000,initialDelay=10000) public void poll(){bot.sondear();} }
